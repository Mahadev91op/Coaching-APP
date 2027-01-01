"use client";

import React, { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import {
  ArrowRight,
  BookOpen,
  CheckCircle2,
  MessageCircle,
  PlayCircle,
  Search,
  Star,
} from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import type { CourseItem } from "@/lib/types";
import { formatInr, isSafeHttpUrl, youtubeEmbedUrl, youtubeThumbnail } from "@/lib/utils";
import { SUPPORT_CONFIG } from "@/lib/androidParity";
import {
  Badge,
  Button,
  Card,
  EmptyState,
  Input,
  Modal,
  SectionHeader,
  SkeletonGrid,
} from "@/components/ui";

export default function CoursesPage() {
  const [courses, setCourses] = useState<CourseItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadTick, setReloadTick] = useState(0);
  const [search, setSearch] = useState("");
  const [catFilter, setCatFilter] = useState("All");
  const [selected, setSelected] = useState<CourseItem | null>(null);

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    getDocs(collection(db, "courses"))
      .then((snap) => {
        const rows = snap.docs
          .map((d) => {
            const data = d.data() as Partial<CourseItem>;
            return {
              ...data,
              id: d.id,
              title: typeof data.title === "string" && data.title.trim() ? data.title : d.id,
            } as CourseItem;
          })
          .sort(
            (a, b) =>
              Number(!!b.featured) - Number(!!a.featured) ||
              (a.title || "").localeCompare(b.title || "")
          );
        setCourses(rows);
      })
      .catch((err) => {
        setError(err instanceof Error ? err.message : "Failed to load courses from database.");
      })
      .finally(() => setLoading(false));
  }, [reloadTick]);

  const categories = useMemo(() => {
    const set = new Set<string>();
    courses.forEach((c) => {
      if (c.category?.trim()) set.add(c.category.trim());
    });
    return ["All", ...Array.from(set).sort((a, b) => a.localeCompare(b))];
  }, [courses]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return courses.filter((c) => {
      if (catFilter !== "All" && (c.category || "").trim() !== catFilter) return false;
      if (!q) return true;
      return (
        (c.title || "").toLowerCase().includes(q) ||
        (c.subtitle || "").toLowerCase().includes(q) ||
        (c.instructorName || "").toLowerCase().includes(q) ||
        (c.category || "").toLowerCase().includes(q)
      );
    });
  }, [courses, search, catFilter]);

  return (
    <div className="space-y-6 animate-fade-up">
      <SectionHeader
        title="Courses Catalog"
        subtitle="Curated programs taught by DevSam Academy faculty."
        action={
          <Link href="/batches">
            <Button variant="secondary" size="sm">
              Live Batches <ArrowRight className="w-3.5 h-3.5" />
            </Button>
          </Link>
        }
      />

      {courses.length > 0 && (
        <div className="space-y-3">
          <div className="flex flex-col sm:flex-row gap-3 sm:items-center justify-between">
            <div className="relative flex-1 max-w-md">
              <Search className="w-4 h-4 text-muted absolute left-3.5 top-1/2 -translate-y-1/2" />
              <Input
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search course, subject, or faculty..."
                className="pl-10"
              />
            </div>
            <span className="text-xs font-extrabold text-muted tabular-nums">
              {filtered.length} of {courses.length} course{courses.length === 1 ? "" : "s"}
            </span>
          </div>

          {categories.length > 1 && (
            <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
              {categories.map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setCatFilter(cat)}
                  className={`press-scale h-8 px-3.5 rounded-full text-xs font-bold whitespace-nowrap border transition ${
                    catFilter === cat
                      ? "bg-ink text-card border-ink"
                      : "bg-card text-slate border-border-strong hover:bg-well"
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>
          )}
        </div>
      )}

      {loading ? (
        <SkeletonGrid count={6} />
      ) : error ? (
        <EmptyState
          icon={<BookOpen className="w-6 h-6" />}
          title="Could not load courses"
          description={error}
          action={
            <Button variant="secondary" size="sm" onClick={() => setReloadTick((n) => n + 1)}>
              Retry
            </Button>
          }
        />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<BookOpen className="w-6 h-6" />}
          title={courses.length === 0 ? "No catalog courses found in database" : "No matching courses"}
          description={
            courses.length === 0
              ? "There are currently no published courses in the connected database."
              : "Try clearing your search or switching category filter."
          }
          action={
            <Link href="/batches">
              <Button variant="primary" size="sm">
                Explore Batches
              </Button>
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
          {filtered.map((c) => {
            const thumb = isSafeHttpUrl(c.thumbnailUrl)
              ? c.thumbnailUrl
              : youtubeThumbnail(c.sampleVideoId);
            return (
              <Card
                key={c.id}
                padded={false}
                onClick={() => setSelected(c)}
                className="overflow-hidden flex flex-col cursor-pointer hover:border-brand/50 transition group"
              >
                <div className="relative aspect-[16/9] bg-well overflow-hidden">
                  {thumb ? (
                    <img
                      src={thumb}
                      alt={c.title}
                      className="w-full h-full object-cover group-hover:scale-[1.03] transition-transform duration-300"
                    />
                  ) : (
                    <div className="w-full h-full astryx-hero-grid flex items-center justify-center text-brand">
                      <BookOpen className="w-10 h-10 opacity-70" />
                    </div>
                  )}
                  <div className="absolute top-3 left-3 flex gap-1.5">
                    {c.featured && <Badge tone="warning">Featured</Badge>}
                    <Badge tone="neutral">{c.medium}</Badge>
                  </div>
                </div>
                <div className="p-4 flex-1 flex flex-col">
                  <p className="text-[11px] font-extrabold uppercase tracking-wider text-brand">
                    {c.category}
                  </p>
                  <h3 className="text-base font-extrabold text-ink mt-1 group-hover:text-brand transition">
                    {c.title}
                  </h3>
                  {c.subtitle && (
                    <p className="text-xs text-muted mt-1 line-clamp-2">{c.subtitle}</p>
                  )}
                  <div className="flex items-center gap-2 text-xs text-slate font-semibold mt-2 tabular-nums">
                    <span className="inline-flex items-center gap-1 text-warning font-bold">
                      <Star className="w-3.5 h-3.5 fill-current" /> {c.rating || 4.8}
                    </span>
                    <span>•</span>
                    <span>{c.lessonCount || 0} lessons</span>
                    {c.durationLabel && (
                      <>
                        <span>•</span>
                        <span>{c.durationLabel}</span>
                      </>
                    )}
                  </div>
                  <div className="mt-auto pt-3.5 border-t border-border flex items-center justify-between gap-2 tabular-nums">
                    <div>
                      <span className="text-lg font-extrabold text-ink">
                        {c.priceInr <= 0 ? "Free" : formatInr(c.priceInr)}
                      </span>
                      {c.mrpInr > c.priceInr && (
                        <span className="text-xs text-muted line-through ml-1.5">
                          {formatInr(c.mrpInr)}
                        </span>
                      )}
                    </div>
                    <span className="text-xs font-extrabold text-brand">View Details →</span>
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      {/* Course Details & Sample Preview Modal */}
      <Modal
        open={!!selected}
        onClose={() => setSelected(null)}
        title={selected?.title || "Course Details"}
        subtitle={
          selected
            ? `${selected.category} • ${selected.medium}${
                selected.instructorName ? ` • ${selected.instructorName}` : ""
              }`
            : ""
        }
        maxWidth="max-w-lg"
      >
        {selected && (
          <div className="space-y-4">
            {selected.sampleVideoId && (
              <div className="aspect-video w-full rounded-card overflow-hidden bg-black border border-border">
                <iframe
                  src={youtubeEmbedUrl(selected.sampleVideoId)}
                  title={`${selected.title} preview`}
                  className="w-full h-full"
                  allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                  allowFullScreen
                />
              </div>
            )}

            {selected.subtitle && (
              <p className="text-sm text-slate leading-relaxed">{selected.subtitle}</p>
            )}

            <div className="flex flex-wrap gap-2 text-xs font-bold">
              <Badge tone="warning">
                <Star className="w-3 h-3 fill-current" /> {selected.rating || 4.8}
                {selected.reviewCount ? ` (${selected.reviewCount})` : ""}
              </Badge>
              <Badge tone="neutral">
                <PlayCircle className="w-3 h-3" /> {selected.lessonCount || 0} lessons
              </Badge>
              {selected.durationLabel && <Badge tone="neutral">{selected.durationLabel}</Badge>}
            </div>

            {selected.highlights && selected.highlights.length > 0 && (
              <div className="space-y-2 pt-2 border-t border-border">
                <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
                  Highlights
                </p>
                <div className="space-y-1.5">
                  {selected.highlights.map((h, i) => (
                    <div key={i} className="flex items-start gap-2 text-sm text-slate">
                      <CheckCircle2 className="w-4 h-4 text-success shrink-0 mt-0.5" />
                      <span>{h}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            <div className="flex items-center justify-between pt-3 border-t border-border gap-3">
              <div className="tabular-nums">
                <p className="text-[11px] font-bold uppercase text-muted">Fee</p>
                <div className="flex items-baseline gap-1.5">
                  <span className="text-2xl font-extrabold text-ink">
                    {selected.priceInr <= 0 ? "Free" : formatInr(selected.priceInr)}
                  </span>
                  {selected.mrpInr > selected.priceInr && (
                    <span className="text-xs text-muted line-through">
                      {formatInr(selected.mrpInr)}
                    </span>
                  )}
                </div>
              </div>

              <div className="flex items-center gap-2">
                <a
                  href={`https://wa.me/${SUPPORT_CONFIG.whatsappDigits}?text=${encodeURIComponent(
                    `Hi DevSam Academy, I want to know more about "${selected.title}".`
                  )}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="press-scale inline-flex items-center gap-1.5 h-10 px-3.5 rounded-input bg-whatsapp text-white text-xs font-extrabold hover:opacity-90"
                >
                  <MessageCircle className="w-4 h-4" /> Enquire
                </a>
                <Link href="/batches" onClick={() => setSelected(null)}>
                  <Button variant="primary" size="sm" className="h-10">
                    Batches
                  </Button>
                </Link>
              </div>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
}
