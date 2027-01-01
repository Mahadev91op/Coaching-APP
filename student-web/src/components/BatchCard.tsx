"use client";

import React from "react";
import Link from "next/link";
import { Calendar, Bookmark, CheckCircle2 } from "lucide-react";
import type { BatchItem } from "@/lib/types";
import { discountPercent, formatInr } from "@/lib/utils";
import { resolveBatchArtwork } from "@/lib/androidParity";
import { useApp } from "@/lib/store";
import { Badge } from "./ui";

export const BatchCard: React.FC<{ batch: BatchItem }> = ({ batch }) => {
  const { isEnrolled, isBookmarked, toggleBookmark } = useApp();
  const enrolled = isEnrolled(batch.id);
  const bookmarked = isBookmarked(batch.id);
  const off = discountPercent(batch.mrpInr, batch.salePriceInr);
  const bannerSrc = resolveBatchArtwork(batch);

  return (
    <div className="group rounded-panel border border-border-strong bg-card overflow-hidden flex flex-col hover:border-brand/50 transition">
      <Link href={`/batches/${batch.id}`} className="relative aspect-[16/9] bg-well block overflow-hidden">
        <img
          src={bannerSrc}
          alt={batch.title}
          className="w-full h-full object-cover group-hover:scale-[1.03] transition-transform duration-300"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-ink/35 via-transparent to-transparent pointer-events-none" />
        <div className="absolute top-3 left-3 flex flex-wrap gap-1.5">
          {enrolled && (
            <Badge tone="success">
              <CheckCircle2 className="w-3 h-3" /> Enrolled
            </Badge>
          )}
          {batch.statusLabel && <Badge tone="neutral">{batch.statusLabel}</Badge>}
        </div>
        <button
          type="button"
          onClick={(e) => {
            e.preventDefault();
            e.stopPropagation();
            void toggleBookmark({
              noteId: batch.id,
              title: batch.title,
              subject: batch.classTag || "Batch",
              itemType: "BATCH",
              subtitle: batch.subtitle,
              bannerUrl: bannerSrc,
            });
          }}
          aria-label="Bookmark batch"
          className={`press-scale absolute top-3 right-3 w-9 h-9 rounded-full border flex items-center justify-center ${
            bookmarked
              ? "bg-brand text-white border-brand"
              : "bg-card/95 text-ink border-border-strong hover:bg-card"
          }`}
        >
          <Bookmark className={`w-4 h-4 ${bookmarked ? "fill-current" : ""}`} />
        </button>
      </Link>

      <div className="p-4 flex-1 flex flex-col">
        <div className="flex items-center gap-1.5 text-[11px] font-extrabold text-brand uppercase tracking-wider">
          <span>{batch.classTag || "Batch"}</span>
          <span>•</span>
          <span>{batch.medium || "Hindi"}</span>
          {batch.board && (
            <>
              <span>•</span>
              <span className="text-muted truncate">{batch.board}</span>
            </>
          )}
        </div>

        <Link href={`/batches/${batch.id}`} className="mt-1.5">
          <h3 className="text-base font-extrabold text-ink line-clamp-2 group-hover:text-brand transition">
            {batch.title}
          </h3>
        </Link>
        {batch.subtitle && (
          <p className="text-xs text-muted mt-1 line-clamp-2">{batch.subtitle}</p>
        )}

        {batch.startDateLabel && (
          <div className="flex items-center gap-1.5 text-xs text-slate font-semibold mt-2.5">
            <Calendar className="w-3.5 h-3.5 text-muted" />
            <span>Starts {batch.startDateLabel}</span>
          </div>
        )}

        <div className="mt-auto pt-3.5 border-t border-border flex items-center justify-between gap-2">
          <div className="tabular-nums flex items-baseline flex-wrap gap-1.5">
            <span className="text-lg font-extrabold text-ink">
              {batch.salePriceInr <= 0 ? "Free" : formatInr(batch.salePriceInr)}
            </span>
            {batch.mrpInr > batch.salePriceInr && (
              <span className="text-xs text-muted line-through">
                {formatInr(batch.mrpInr)}
              </span>
            )}
            {off > 0 && (
              <Badge tone="success">
                {off}% OFF
              </Badge>
            )}
          </div>
          <Link
            href={enrolled ? `/classroom/${batch.id}` : `/batches/${batch.id}`}
            className="press-scale h-9 px-3.5 rounded-lg bg-ink text-card text-xs font-extrabold inline-flex items-center hover:opacity-90 shrink-0"
          >
            {enrolled ? "Study" : "Explore"}
          </Link>
        </div>
      </div>
    </div>
  );
};
