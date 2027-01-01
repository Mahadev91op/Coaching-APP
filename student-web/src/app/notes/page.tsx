"use client";

import React, { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { Bookmark, CheckCircle2, FileText, RotateCcw, Search, Star } from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type { StandaloneNote } from "@/lib/types";
import { formatInr } from "@/lib/utils";
import { resolveNoteArtwork } from "@/lib/androidParity";
import { Badge, Button, Card, EmptyState, Input, SectionHeader, SkeletonGrid } from "@/components/ui";

export default function NotesStorePage() {
  const { isEnrolled, isBookmarked, toggleBookmark } = useApp();
  const [notes, setNotes] = useState<StandaloneNote[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadTick, setReloadTick] = useState(0);
  const [search, setSearch] = useState("");
  const [priceTab, setPriceTab] = useState<"ALL" | "FREE" | "PAID">("ALL");
  const [subjectFilter, setSubjectFilter] = useState<string>("All");
  const [mediumFilter, setMediumFilter] = useState<string>("All");
  const [sortBy, setSortBy] = useState<"TITLE" | "PRICE_ASC" | "PRICE_DESC" | "RATING">("TITLE");

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    getDocs(collection(db, "standaloneNotes"))
      .then((snap) => {
        const rows = snap.docs
          .map((d) => {
            const data = d.data() as Partial<StandaloneNote>;
            return {
              ...data,
              id: d.id,
              title: typeof data.title === "string" && data.title.trim() ? data.title : d.id,
              isEnabled: data.isEnabled !== false,
            } as StandaloneNote;
          })
          .filter((n) => n.isEnabled !== false)
          .sort((a, b) => (a.title || "").localeCompare(b.title || ""));
        setNotes(rows);
      })
      .catch((err) => {
        setError(err instanceof Error ? err.message : "Failed to load notes from database.");
      })
      .finally(() => setLoading(false));
  }, [reloadTick]);

  // 100% DB-driven Subject & Medium chips mirroring Android NotesStoreScreen.kt
  const subjects = useMemo(() => {
    const set = new Set<string>();
    notes.forEach((n) => {
      if (n.subject?.trim()) set.add(n.subject.trim());
    });
    return ["All", ...Array.from(set).sort((a, b) => a.localeCompare(b))];
  }, [notes]);

  const mediums = useMemo(() => {
    const set = new Set<string>();
    notes.forEach((n) => {
      if (n.medium?.trim()) set.add(n.medium.trim());
    });
    return ["All", ...Array.from(set).sort((a, b) => a.localeCompare(b))];
  }, [notes]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    const list = notes.filter((n) => {
      if (priceTab === "FREE" && (n.priceInr || 0) > 0) return false;
      if (priceTab === "PAID" && (n.priceInr || 0) <= 0) return false;
      if (subjectFilter !== "All" && (n.subject || "").trim() !== subjectFilter) return false;
      if (mediumFilter !== "All" && (n.medium || "").trim() !== mediumFilter) return false;
      if (!q) return true;
      return (
        (n.title || "").toLowerCase().includes(q) ||
        (n.subject || "").toLowerCase().includes(q) ||
        (n.category || "").toLowerCase().includes(q) ||
        (n.chapterTitle || "").toLowerCase().includes(q)
      );
    });
    return [...list].sort((a, b) => {
      if (sortBy === "PRICE_ASC") return (a.priceInr || 0) - (b.priceInr || 0);
      if (sortBy === "PRICE_DESC") return (b.priceInr || 0) - (a.priceInr || 0);
      if (sortBy === "RATING") return (b.rating || 0) - (a.rating || 0);
      return (a.title || "").localeCompare(b.title || "");
    });
  }, [notes, search, priceTab, subjectFilter, mediumFilter, sortBy]);

  const hasFilters =
    priceTab !== "ALL" ||
    subjectFilter !== "All" ||
    mediumFilter !== "All" ||
    sortBy !== "TITLE" ||
    search.trim() !== "";

  return (
    <div className="space-y-6 animate-fade-up">
      <SectionHeader
        title="Notes Store"
        subtitle="Handwritten PDFs, formula sheets, and revision packs synced directly with your account."
        action={
          hasFilters && (
            <Button
              variant="secondary"
              size="sm"
              onClick={() => {
                setPriceTab("ALL");
                setSubjectFilter("All");
                setMediumFilter("All");
                setSortBy("TITLE");
                setSearch("");
              }}
            >
              <RotateCcw className="w-3.5 h-3.5" /> Reset Filters
            </Button>
          )
        }
      />

      <div className="space-y-3">
        <div className="flex flex-col sm:flex-row gap-3 sm:items-center justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-muted absolute left-3.5 top-1/2 -translate-y-1/2" />
            <Input
              placeholder="Search subject, chapter, or note title..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="pl-10"
            />
          </div>
          <div className="flex items-center gap-1.5 flex-wrap">
            {(["ALL", "FREE", "PAID"] as const).map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => setPriceTab(t)}
                className={`press-scale h-9 px-3.5 rounded-full text-xs font-bold border transition ${
                  priceTab === t
                    ? "bg-ink text-card border-ink"
                    : "bg-card text-slate border-border-strong hover:bg-well"
                }`}
              >
                {t === "ALL" ? `All (${notes.length})` : t}
              </button>
            ))}
            {mediums.length > 2 && (
              <select
                value={mediumFilter}
                onChange={(e) => setMediumFilter(e.target.value)}
                className="h-9 px-3 rounded-full text-xs font-bold border border-border-strong bg-card text-ink"
              >
                {mediums.map((m) => (
                  <option key={m} value={m}>
                    {m === "All" ? "All Mediums" : m}
                  </option>
                ))}
              </select>
            )}
            <select
              value={sortBy}
              onChange={(e) => setSortBy(e.target.value as typeof sortBy)}
              aria-label="Sort notes"
              className="h-9 px-3 rounded-full text-xs font-bold border border-border-strong bg-card text-ink"
            >
              <option value="TITLE">Sort: A–Z</option>
              <option value="PRICE_ASC">Price: Low–High</option>
              <option value="PRICE_DESC">Price: High–Low</option>
              <option value="RATING">Top Rated</option>
            </select>
          </div>
        </div>

        {/* DB-Driven Subject Chips */}
        {subjects.length > 1 && (
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
            {subjects.map((sub) => (
              <button
                key={sub}
                type="button"
                onClick={() => setSubjectFilter(sub)}
                className={`press-scale h-8 px-3 rounded-full text-xs font-bold whitespace-nowrap border transition ${
                  subjectFilter === sub
                    ? "bg-pastel-teal-bg text-pastel-teal-fg border-teal/30"
                    : "bg-card text-slate border-border hover:bg-well"
                }`}
              >
                {sub}
              </button>
            ))}
          </div>
        )}
      </div>

      {loading ? (
        <SkeletonGrid count={6} />
      ) : error ? (
        <EmptyState
          icon={<FileText className="w-6 h-6" />}
          title="Could not load notes"
          description={error}
          action={
            <Button variant="secondary" size="sm" onClick={() => setReloadTick((n) => n + 1)}>
              Retry
            </Button>
          }
        />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<FileText className="w-6 h-6" />}
          title={notes.length === 0 ? "No notes found in database" : "No notes found"}
          description={
            notes.length === 0
              ? "There are currently no published notes in the connected database."
              : "Try clearing your search or switching subject/price filters."
          }
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
          {filtered.map((n) => {
            const unlocked = (n.priceInr || 0) <= 0 || isEnrolled(n.id);
            const saved = isBookmarked(n.id);
            const coverSrc = resolveNoteArtwork(n);
            return (
              <Card key={n.id} padded={false} className="overflow-hidden flex flex-col hover:border-teal/50 transition">
                <Link href={`/notes/${n.id}`} className="relative h-44 bg-well block overflow-hidden">
                  <img
                    src={coverSrc}
                    alt={n.title}
                    className="w-full h-full object-cover hover:scale-[1.03] transition-transform duration-300"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-ink/30 via-transparent to-transparent pointer-events-none" />
                  <div className="absolute top-3 left-3 flex gap-1.5">
                    <Badge tone={n.fileType === "image" ? "warning" : "brand"}>
                      {(n.fileType || "pdf").toUpperCase()}
                    </Badge>
                    {unlocked && (
                      <Badge tone="success">
                        <CheckCircle2 className="w-3 h-3" /> {n.priceInr <= 0 ? "Free" : "Unlocked"}
                      </Badge>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={(e) => {
                      e.preventDefault();
                      e.stopPropagation();
                      void toggleBookmark({
                        noteId: n.id,
                        title: n.title,
                        subject: n.subject || "Notes",
                        itemType: "NOTE",
                        subtitle: n.chapterTitle,
                        bannerUrl: coverSrc,
                      });
                    }}
                    aria-label="Bookmark note"
                    className={`press-scale absolute top-3 right-3 w-9 h-9 rounded-full border flex items-center justify-center ${
                      saved
                        ? "bg-brand text-white border-brand"
                        : "bg-card/95 text-ink border-border-strong"
                    }`}
                  >
                    <Bookmark className={`w-4 h-4 ${saved ? "fill-current" : ""}`} />
                  </button>
                </Link>

                <div className="p-4 flex-1 flex flex-col">
                  <p className="text-[11px] font-extrabold uppercase tracking-wider text-teal">
                    {n.subject} • {n.category}
                  </p>
                  <Link href={`/notes/${n.id}`}>
                    <h3 className="text-base font-extrabold text-ink mt-1 line-clamp-2 hover:text-brand">
                      {n.title}
                    </h3>
                  </Link>
                  <div className="flex items-center gap-2 text-xs text-muted mt-1.5 tabular-nums">
                    <span>{n.pageCount} pages</span>
                    <span>•</span>
                    <span>{n.medium}</span>
                    {n.rating > 0 && (
                      <>
                        <span>•</span>
                        <span className="inline-flex items-center gap-0.5 text-warning font-bold">
                          <Star className="w-3 h-3 fill-current" /> {n.rating}
                        </span>
                      </>
                    )}
                  </div>
                  <div className="mt-auto pt-3.5 border-t border-border flex items-center justify-between gap-2">
                    <div className="tabular-nums">
                      {n.priceInr <= 0 ? (
                        <span className="text-base font-extrabold text-success">Free</span>
                      ) : (
                        <>
                          <span className="text-lg font-extrabold text-ink">
                            {formatInr(n.priceInr)}
                          </span>
                          {n.mrpInr > n.priceInr && (
                            <span className="text-xs text-muted line-through ml-1.5">
                              {formatInr(n.mrpInr)}
                            </span>
                          )}
                        </>
                      )}
                    </div>
                    <Link
                      href={unlocked ? `/notes/${n.id}` : `/checkout/NOTE/${n.id}`}
                      className="press-scale h-9 px-3.5 rounded-lg bg-ink text-card text-xs font-extrabold inline-flex items-center"
                    >
                      {unlocked ? "Read Note" : "Buy Now"}
                    </Link>
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      )}
    </div>
  );
}
