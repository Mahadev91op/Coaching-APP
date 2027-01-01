"use client";

import React, { useEffect, useState } from "react";
import { BookOpen, Star } from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import type { CourseItem } from "@/lib/types";
import { formatInr, isSafeHttpUrl, youtubeThumbnail } from "@/lib/utils";
import { Badge, Card, EmptyState, SectionHeader, SkeletonGrid } from "@/components/ui";

export default function CoursesPage() {
  const [courses, setCourses] = useState<CourseItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }
    getDocs(collection(db, "courses"))
      .then((snap) => {
        const rows = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<CourseItem, "id">) }))
          .sort((a, b) => Number(!!b.featured) - Number(!!a.featured) || a.title.localeCompare(b.title));
        setCourses(rows);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6 animate-fade-up">
      <SectionHeader
        title="Courses Catalog"
        subtitle="Curated programs taught by DevSam Academy faculty."
      />

      {loading ? (
        <SkeletonGrid count={6} />
      ) : courses.length === 0 ? (
        <EmptyState
          icon={<BookOpen className="w-6 h-6" />}
          title="No catalog courses yet"
          description="Explore our Batches section to view live and recorded courses."
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
          {courses.map((c) => {
            const thumb = isSafeHttpUrl(c.thumbnailUrl)
              ? c.thumbnailUrl
              : youtubeThumbnail(c.sampleVideoId);
            return (
              <Card key={c.id} padded={false} className="overflow-hidden flex flex-col">
                <div className="relative h-40 bg-well">
                  {thumb ? (
                    <img src={thumb} alt={c.title} className="w-full h-full object-cover" />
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
                  <p className="text-[11px] font-bold uppercase tracking-wider text-brand">
                    {c.category}
                  </p>
                  <h3 className="text-base font-extrabold text-ink mt-1">{c.title}</h3>
                  {c.subtitle && (
                    <p className="text-xs text-muted mt-1 line-clamp-2">{c.subtitle}</p>
                  )}
                  <div className="flex items-center gap-2 text-xs text-slate font-semibold mt-2 tabular-nums">
                    <span className="inline-flex items-center gap-1 text-warning font-bold">
                      <Star className="w-3.5 h-3.5 fill-current" /> {c.rating}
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
                  <div className="mt-auto pt-3.5 border-t border-border flex items-center justify-between tabular-nums">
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
                    <span className="text-xs font-bold text-muted">{c.instructorName}</span>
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
