"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Layers, Search } from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import { VALID_CATEGORIES, type BatchItem, type CategoryOption } from "@/lib/types";
import { matchesGoalFilter } from "@/lib/utils";
import { BatchCard } from "@/components/BatchCard";
import { EmptyState, Input, SectionHeader, SkeletonGrid } from "@/components/ui";

export default function BatchesPage() {
  const { selectedCategory } = useApp();
  const [batches, setBatches] = useState<BatchItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [catFilter, setCatFilter] = useState<CategoryOption>(selectedCategory);
  const [mediumFilter, setMediumFilter] = useState<string>("ALL");

  useEffect(() => {
    setCatFilter(selectedCategory);
  }, [selectedCategory]);

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }
    getDocs(collection(db, "batches"))
      .then((snap) => {
        const rows = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<BatchItem, "id">) }))
          .filter((b) => b.isEnabled !== false)
          .sort((a, b) => a.title.localeCompare(b.title));
        setBatches(rows);
      })
      .finally(() => setLoading(false));
  }, []);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return batches.filter((b) => {
      if (
        !matchesGoalFilter(catFilter, null, {
          classTag: b.classTag,
          title: b.title,
          goalTags: b.goalTags,
        })
      ) {
        return false;
      }
      if (mediumFilter !== "ALL" && (b.medium || "").toLowerCase() !== mediumFilter.toLowerCase()) {
        return false;
      }
      if (!q) return true;
      return (
        b.title.toLowerCase().includes(q) ||
        (b.subtitle || "").toLowerCase().includes(q) ||
        (b.subjectsSummary || "").toLowerCase().includes(q) ||
        (b.board || "").toLowerCase().includes(q)
      );
    });
  }, [batches, search, catFilter, mediumFilter]);

  return (
    <div className="space-y-6 animate-fade-up">
      <SectionHeader
        title="Explore Batches"
        subtitle="Structured live & recorded courses with DPPs, handwritten PDFs, and mock tests."
      />

      {/* Search & Filters */}
      <div className="flex flex-col lg:flex-row gap-3 lg:items-center justify-between">
        <div className="relative flex-1 max-w-md">
          <Search className="w-4 h-4 text-muted absolute left-3.5 top-1/2 -translate-y-1/2" />
          <Input
            placeholder="Search batch, subject, or board..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="pl-10"
          />
        </div>
        <div className="flex flex-wrap items-center gap-1.5">
          {VALID_CATEGORIES.map((cat) => (
            <button
              key={cat}
              onClick={() => setCatFilter(cat)}
              className={`h-9 px-3 rounded-full text-xs font-bold border transition ${
                catFilter === cat
                  ? "bg-ink text-card border-ink"
                  : "bg-card text-slate border-border-strong hover:bg-well"
              }`}
            >
              {cat}
            </button>
          ))}
          <select
            value={mediumFilter}
            onChange={(e) => setMediumFilter(e.target.value)}
            className="h-9 px-3 rounded-full text-xs font-bold border border-border-strong bg-card text-ink"
          >
            <option value="ALL">All Mediums</option>
            <option value="Hindi">Hindi</option>
            <option value="English">English</option>
            <option value="Hinglish">Hinglish</option>
          </select>
        </div>
      </div>

      {loading ? (
        <SkeletonGrid count={6} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Layers className="w-6 h-6" />}
          title="No matching batches"
          description="Try clearing your search or switching category filters to see all available courses."
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
          {filtered.map((b) => (
            <BatchCard key={b.id} batch={b} />
          ))}
        </div>
      )}
    </div>
  );
}
