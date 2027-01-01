"use client";

import React, { useEffect, useState } from "react";
import { ExternalLink, Megaphone, Pin } from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import type { AnnouncementItem } from "@/lib/types";
import { formatIstDateTime, isSafeHttpUrl } from "@/lib/utils";
import { Badge, Card, EmptyState, SectionHeader } from "@/components/ui";

export default function AnnouncementsPage() {
  const [items, setItems] = useState<AnnouncementItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }
    getDocs(collection(db, "announcements"))
      .then((snap) => {
        const now = Date.now();
        const rows = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<AnnouncementItem, "id">) }))
          .filter(
            (a) =>
              a.isActive !== false &&
              (!a.expiresAtMillis || a.expiresAtMillis > now)
          )
          .sort(
            (a, b) =>
              Number(!!b.isPinned) - Number(!!a.isPinned) ||
              (b.createdAtMillis || 0) - (a.createdAtMillis || 0)
          );
        setItems(rows);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-6 animate-fade-up max-w-4xl mx-auto">
      <SectionHeader
        title="Announcements & Live Alerts"
        subtitle="Exam notices, live class links, and important updates from DevSam Academy."
      />

      {loading ? (
        <Card className="py-12 text-center text-sm text-muted">Loading announcements…</Card>
      ) : items.length === 0 ? (
        <EmptyState
          icon={<Megaphone className="w-6 h-6" />}
          title="No active announcements"
          description="You are all caught up — new updates will show up here automatically."
        />
      ) : (
        <div className="space-y-4">
          {items.map((a) => (
            <Card key={a.id} className={`space-y-3 ${a.isPinned ? "border-brand/50" : ""}`}>
              {isSafeHttpUrl(a.bannerUrl) && (
                <img
                  src={a.bannerUrl}
                  alt={a.title}
                  className="w-full h-48 object-cover rounded-card border border-border"
                />
              )}
              <div className="flex flex-wrap items-center gap-1.5">
                {a.isPinned && (
                  <Badge tone="brand">
                    <Pin className="w-3 h-3" /> Pinned
                  </Badge>
                )}
                <Badge
                  tone={
                    a.priority === "URGENT"
                      ? "danger"
                      : a.priority === "HIGH"
                      ? "warning"
                      : "neutral"
                  }
                >
                  {a.priority}
                </Badge>
                {a.category && <Badge tone="neutral">{a.category}</Badge>}
              </div>
              <h2 className="text-lg font-extrabold text-ink">{a.title}</h2>
              <p className="text-sm text-slate whitespace-pre-line leading-relaxed">{a.message}</p>
              <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-border text-xs text-muted">
                <span>
                  {a.authorName || "DevSam Academy"} •{" "}
                  {a.createdAtMillis ? formatIstDateTime(a.createdAtMillis) : a.postedLabel || ""}
                </span>
                {isSafeHttpUrl(a.liveLink) && (
                  <a
                    href={a.liveLink}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1 font-extrabold text-brand hover:underline"
                  >
                    {a.ctaLabel || "Open Update"} <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                )}
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
