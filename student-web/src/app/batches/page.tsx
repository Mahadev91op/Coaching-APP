"use client";

import React, { useEffect, useMemo, useState } from "react";
import { Layers, Search, RotateCcw } from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import { VALID_CATEGORIES, type BatchItem, type CategoryOption } from "@/lib/types";
import { matchesGoalFilter } from "@/lib/utils";
import { BatchCard } from "@/components/BatchCard";
import { Button, EmptyState, Input, SectionHeader, SkeletonGrid } from "@/components/ui";

export default function BatchesPage() {
  const { selectedCategory } = useApp();
  const [batches, setBatches] = useState<BatchItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadTick, setReloadTick] = useState(0);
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
    setLoading(true);
    setError(null);
    getDocs(collection(db, "batches"))
      .then((snap) => {
        const rows = snap.docs
          .map((d) => {
            const data = d.data() as Partial<BatchItem>;
            return {
              ...data,
              id: d.id,
              title: typeof data.title === "string" && data.title.trim() ? data.title : d.id,
              isEnabled: data.isEnabled !== false,
            } as BatchItem;
          })
          .filter((b) => b.isEnabled !== false)
          .sort((a, b) => (a.title || "").localeCompare(b.title || ""));
        setBatches(rows);
      })
      .catch((err) => {
        setError(err instanceof Error ? err.message : "Failed to load batches from database.");
      })
      .finally(() => setLoading(false));
  }, [reloadTick]);

  // 100% DB-driven medium options from active batches
  const mediumOptions = useMemo(() => {
    const set = new Set<string>();
    batches.forEach((b) => {
      if (b.medium?.trim()) set.add(b.medium.trim());
    });
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  }, [batches]);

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
        (b.title || "").toLowerCase().includes(q) ||
        (b.subtitle || "").toLowerCase().includes(q) ||
        (b.subjectsSummary || "").toLowerCase().includes(q) ||
        (b.board || "").toLowerCase().includes(q)
      );
    });
  }, [batches, search, catFilter, mediumFilter]);

  const hasActiveFilters = catFilter !== "All" || mediumFilter !== "ALL" || search.trim() !== "";

  return (
    <div className="space-y-6 animate-fade-up">
      <SectionHeader
        title="Explore Batches"
        subtitle="Structured live & recorded courses with DPPs, handwritten PDFs, and bilingual mock tests."
        action={
          hasActiveFilters && (
            <Button
              variant="secondary"
              size="sm"
              onClick={() => {
                setCatFilter("All");
                setMediumFilter("ALL");
                setSearch("");
              }}
            >
              <RotateCcw className="w-3.5 h-3.5" /> Reset Filters
            </Button>
          )
        }
      />

      {/* Search & DB-Driven Filters */}
      <div className="space-y-3">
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
          <span className="text-xs font-extrabold text-muted tabular-nums">
            Showing {filtered.length} of {batches.length} batch{batches.length === 1 ? "" : "es"}
          </span>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {VALID_CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              onClick={() => setCatFilter(cat)}
              className={`press-scale h-9 px-3.5 rounded-full text-xs font-bold border transition ${
                catFilter === cat
                  ? "bg-ink text-card border-ink"
                  : "bg-card text-slate border-border-strong hover:bg-well"
              }`}
            >
              {cat}
            </button>
          ))}

          {mediumOptions.length > 0 && (
            <select
              value={mediumFilter}
              onChange={(e) => setMediumFilter(e.target.value)}
              className="h-9 px-3 rounded-full text-xs font-bold border border-border-strong bg-card text-ink"
            >
              <option value="ALL">All Mediums</option>
              {mediumOptions.map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </select>
          )}
        </div>
      </div>

      {loading ? (
        <SkeletonGrid count={6} />
      ) : error ? (
        <EmptyState
          icon={<Layers className="w-6 h-6" />}
          title="Could not load batches"
          description={error}
          action={
            <Button variant="secondary" size="sm" onClick={() => setReloadTick((n) => n + 1)}>
              Retry
            </Button>
          }
        />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Layers className="w-6 h-6" />}
          title={batches.length === 0 ? "No batches found in database" : "No matching batches"}
          description={
            batches.length === 0
              ? "There are currently no published batches in the connected database."
              : "Try clearing your search or switching category filters to see all available courses."
          }
          action={
            hasActiveFilters && (
              <Button
                variant="primary"
                size="sm"
                onClick={() => {
                  setCatFilter("All");
                  setMediumFilter("ALL");
                  setSearch("");
                }}
              >
                Show All Batches
              </Button>
            )
          }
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
