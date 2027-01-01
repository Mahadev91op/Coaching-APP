"use client";

import React, { useEffect, useMemo, useState } from "react";
import { ExternalLink, Megaphone, Pin, Search } from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import type { AnnouncementItem } from "@/lib/types";
import { formatIstDateTime, isSafeHttpUrl } from "@/lib/utils";
import { Badge, Button, Card, EmptyState, Input, SectionHeader } from "@/components/ui";

type NoticeFilter = "ALL" | "PINNED" | "URGENT" | "HIGH";

export default function AnnouncementsPage() {
  const [items, setItems] = useState<AnnouncementItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadTick, setReloadTick] = useState(0);
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState<NoticeFilter>("ALL");

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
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
      .catch((err) => {
        setError(err instanceof Error ? err.message : "Failed to load announcements from database.");
      })
      .finally(() => setLoading(false));
  }, [reloadTick]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return items.filter((a) => {
      if (filter === "PINNED" && !a.isPinned) return false;
      if (filter === "URGENT" && a.priority !== "URGENT") return false;
      if (filter === "HIGH" && a.priority !== "HIGH") return false;
      if (!q) return true;
      return (
        (a.title || "").toLowerCase().includes(q) ||
        (a.message || "").toLowerCase().includes(q) ||
        (a.category || "").toLowerCase().includes(q)
      );
    });
  }, [items, search, filter]);

  return (
    <div className="space-y-6 animate-fade-up max-w-4xl mx-auto">
      <SectionHeader
        title="Announcements & Live Alerts"
        subtitle="Exam notices, live class links, and important updates from DevSam Academy."
      />

      {items.length > 0 && (
        <div className="flex flex-col sm:flex-row gap-3 sm:items-center justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-muted absolute left-3.5 top-1/2 -translate-y-1/2" />
            <Input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search announcements..."
              className="pl-10"
            />
          </div>
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-1">
            {(["ALL", "PINNED", "URGENT", "HIGH"] as const).map((key) => (
              <button
                key={key}
                type="button"
                onClick={() => setFilter(key)}
                className={`press-scale h-8 px-3.5 rounded-full text-xs font-bold whitespace-nowrap border transition ${
                  filter === key
                    ? "bg-ink text-card border-ink"
                    : "bg-card text-slate border-border-strong hover:bg-well"
                }`}
              >
                {key === "ALL" ? `All (${items.length})` : key[0] + key.slice(1).toLowerCase()}
              </button>
            ))}
          </div>
        </div>
      )}

      {loading ? (
        <Card className="py-12 text-center text-sm text-muted">Loading announcements…</Card>
      ) : error ? (
        <EmptyState
          icon={<Megaphone className="w-6 h-6" />}
          title="Could not load announcements"
          description={error}
          action={
            <Button variant="secondary" size="sm" onClick={() => setReloadTick((n) => n + 1)}>
              Retry
            </Button>
          }
        />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Megaphone className="w-6 h-6" />}
          title={items.length === 0 ? "No active announcements" : "No matching notices"}
          description={
            items.length === 0
              ? "You are all caught up — new updates will show up here automatically."
              : "Try switching filter tabs or clearing your search."
          }
        />
      ) : (
        <div className="space-y-4">
          {filtered.map((a) => (
            <Card key={a.id} className={`space-y-3 ${a.isPinned ? "border-brand/50" : ""}`}>
              {isSafeHttpUrl(a.bannerUrl) && (
                <img
                  src={a.bannerUrl}
                  alt={a.title}
                  className="w-full h-44 sm:h-52 object-cover rounded-card border border-border"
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
