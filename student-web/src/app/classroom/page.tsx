"use client";

import React, { Suspense, useEffect, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import {
  PlaySquare,
  FileText,
  ArrowRight,
  LogIn,
  BookOpen,
  Bookmark,
  ShoppingBag,
  Trash2,
} from "lucide-react";
import { useApp } from "@/lib/store";
import { formatInr, formatTimestamp } from "@/lib/utils";
import { Badge, Button, Card, EmptyState, SectionHeader } from "@/components/ui";

type HubTab = "batches" | "notes" | "orders" | "saved";

function ClassroomHubContent() {
  const searchParams = useSearchParams();
  const { user, enrollments, orders, bookmarks, toggleBookmark, openAuthModal } = useApp();

  const initialParam = (searchParams.get("tab") || "batches").toLowerCase();
  const validInitial: HubTab =
    initialParam === "notes" || initialParam === "orders" || initialParam === "saved"
      ? initialParam
      : "batches";

  const [tab, setTab] = useState<HubTab>(validInitial);

  useEffect(() => {
    if (
      initialParam === "batches" ||
      initialParam === "notes" ||
      initialParam === "orders" ||
      initialParam === "saved"
    ) {
      setTab(initialParam);
    }
  }, [initialParam]);

  const courses = enrollments.filter((e) => e.itemType === "COURSE");
  const unlockedNotes = enrollments.filter((e) => e.itemType === "NOTE");

  if (!user) {
    return (
      <div className="space-y-6 animate-fade-up">
        <SectionHeader
          title="My Classes"
          subtitle="Batches, unlocked notes, order receipts, and saved bookmarks — synced with Android."
        />
        <EmptyState
          icon={<PlaySquare className="w-6 h-6" />}
          title="Sign in to open your classroom"
          description="Use the same Google account as your DevSam Academy Android app to sync all enrolled batches, notes, orders, and bookmarks."
          action={
            <Button
              variant="dark"
              onClick={() => openAuthModal("Sign in with Google to access your classroom hub.")}
            >
              <LogIn className="w-4 h-4" /> Sign in with Google
            </Button>
          }
        />
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-fade-up">
      <SectionHeader
        title="My Classes"
        subtitle="Your complete classroom hub synced live with the DevSam Academy Android app."
        action={
          <Link href="/batches">
            <Button variant="secondary" size="sm">
              Explore More Batches
            </Button>
          </Link>
        }
      />

      {/* 4-Tab Bar mirroring Android MyClassesScreen.kt: Batches | Notes | Orders | Saved */}
      <div className="flex items-center gap-1.5 p-1.5 rounded-panel border border-border-strong bg-well w-full sm:w-fit overflow-x-auto no-scrollbar">
        {(
          [
            ["batches", `Batches (${courses.length})`, BookOpen],
            ["notes", `Notes (${unlockedNotes.length})`, FileText],
            ["orders", `Orders (${orders.length})`, ShoppingBag],
            ["saved", `Saved (${bookmarks.length})`, Bookmark],
          ] as const
        ).map(([key, label, Icon]) => {
          const active = tab === key;
          return (
            <button
              key={key}
              type="button"
              onClick={() => setTab(key)}
              className={`press-scale inline-flex items-center gap-1.5 h-9 px-3.5 rounded-input text-xs font-extrabold whitespace-nowrap shrink-0 transition ${
                active
                  ? "bg-card text-ink border border-border shadow-sm"
                  : "text-muted hover:text-ink border border-transparent"
              }`}
            >
              <Icon className={`w-3.5 h-3.5 ${active ? "text-brand" : ""}`} />
              <span>{label}</span>
            </button>
          );
        })}
      </div>

      {/* TAB 1: BATCHES */}
      {tab === "batches" &&
        (courses.length === 0 ? (
          <EmptyState
            icon={<BookOpen className="w-6 h-6" />}
            title="No enrolled batches yet"
            description="Explore our batches to unlock live classes, DPPs, and bilingual MCQ mock tests."
            action={
              <Link href="/batches">
                <Button variant="primary">Explore Batches</Button>
              </Link>
            }
          />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
            {courses.map((enr) => (
              <Card key={enr.id} className="flex flex-col gap-4">
                <div className="flex items-start justify-between gap-2">
                  <Badge tone="brand">Active Batch</Badge>
                  <span className="text-xs font-extrabold text-ink tabular-nums">
                    {enr.progressPercent || 0}% complete
                  </span>
                </div>
                <h3 className="text-lg font-extrabold text-ink line-clamp-2">{enr.title}</h3>
                <div className="w-full h-2 rounded-full bg-well overflow-hidden">
                  <div
                    className="h-full bg-brand rounded-full transition-all"
                    style={{ width: `${Math.min(100, enr.progressPercent || 0)}%` }}
                  />
                </div>
                <p className="text-xs text-muted tabular-nums">
                  {(enr.completedLessonIds || []).length} lessons completed •{" "}
                  {(enr.completedDppIds || []).length} DPPs done
                </p>
                <Link href={`/classroom/${enr.itemId}`} className="mt-auto">
                  <Button variant="dark" className="w-full">
                    Open Classroom <ArrowRight className="w-4 h-4" />
                  </Button>
                </Link>
              </Card>
            ))}
          </div>
        ))}

      {/* TAB 2: NOTES */}
      {tab === "notes" &&
        (unlockedNotes.length === 0 ? (
          <EmptyState
            icon={<FileText className="w-6 h-6" />}
            title="No unlocked notes yet"
            description="Browse the Notes Store for free PDFs or purchase complete handwritten revision packs."
            action={
              <Link href="/notes">
                <Button variant="primary">Browse Notes Store</Button>
              </Link>
            }
          />
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {unlockedNotes.map((note) => (
              <Link
                key={note.id}
                href={`/notes/${note.itemId}`}
                className="press-scale rounded-card border border-border-strong bg-card p-4 flex items-center justify-between gap-3 hover:border-teal/50"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <div className="w-10 h-10 rounded-input bg-pastel-teal-bg text-pastel-teal-fg flex items-center justify-center shrink-0">
                    <FileText className="w-5 h-5" />
                  </div>
                  <div className="min-w-0">
                    <p className="text-sm font-extrabold text-ink truncate">{note.title}</p>
                    <p className="text-[11px] text-success font-bold">Unlocked • Read Now</p>
                  </div>
                </div>
                <ArrowRight className="w-4 h-4 text-muted shrink-0" />
              </Link>
            ))}
          </div>
        ))}

      {/* TAB 3: ORDERS */}
      {tab === "orders" &&
        (orders.length === 0 ? (
          <EmptyState
            icon={<ShoppingBag className="w-6 h-6" />}
            title="No orders yet"
            description="Every batch or note purchase receipt and verification status will appear here."
          />
        ) : (
          <Card padded={false} className="overflow-hidden divide-y divide-border">
            {orders.map((o) => (
              <div
                key={o.id}
                className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <p className="text-sm font-extrabold text-ink truncate">{o.itemTitle}</p>
                    <Badge tone="neutral">{o.itemType}</Badge>
                  </div>
                  <p className="text-xs text-muted font-mono mt-0.5 truncate">
                    {o.orderCode || o.id.slice(0, 10)} • UTR: {o.utrNumber || "—"} •{" "}
                    {formatTimestamp(o.createdAt)}
                  </p>
                </div>
                <div className="flex items-center gap-2.5 shrink-0 tabular-nums">
                  <span className="text-base font-extrabold text-ink">
                    {formatInr(o.finalAmountInr)}
                  </span>
                  <Badge
                    tone={
                      o.status === "APPROVED"
                        ? "success"
                        : o.status === "REJECTED"
                        ? "danger"
                        : "warning"
                    }
                  >
                    {o.status.replace(/_/g, " ")}
                  </Badge>
                </div>
              </div>
            ))}
          </Card>
        ))}

      {/* TAB 4: SAVED */}
      {tab === "saved" &&
        (bookmarks.length === 0 ? (
          <EmptyState
            icon={<Bookmark className="w-6 h-6" />}
            title="Nothing saved yet"
            description="Tap the bookmark icon on any batch or note to revisit it quickly right here."
          />
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {bookmarks.map((b) => (
              <Card key={b.id} className="flex items-center justify-between gap-3">
                <Link
                  href={b.itemType === "BATCH" ? `/batches/${b.noteId}` : `/notes/${b.noteId}`}
                  className="min-w-0 flex-1"
                >
                  <Badge tone={b.itemType === "BATCH" ? "brand" : "neutral"}>
                    {b.itemType || "NOTE"}
                  </Badge>
                  <p className="text-sm font-extrabold text-ink truncate mt-1 hover:text-brand">
                    {b.title}
                  </p>
                  <p className="text-xs text-muted truncate">{b.subject}</p>
                </Link>
                <button
                  type="button"
                  onClick={() =>
                    void toggleBookmark({
                      noteId: b.noteId,
                      title: b.title,
                      subject: b.subject,
                      itemType: b.itemType,
                    })
                  }
                  aria-label="Remove bookmark"
                  className="w-9 h-9 rounded-lg text-muted hover:text-danger hover:bg-danger-soft flex items-center justify-center shrink-0"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </Card>
            ))}
          </div>
        ))}
    </div>
  );
}

export default function ClassroomIndexPage() {
  return (
    <Suspense fallback={<Card className="py-14 text-center text-sm text-muted">Loading My Classes…</Card>}>
      <ClassroomHubContent />
    </Suspense>
  );
}
