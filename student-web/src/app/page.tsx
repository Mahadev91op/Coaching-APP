"use client";

import React, { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import {
  ArrowRight,
  BellRing,
  BookOpen,
  ChevronDown,
  FileText,
  Layers,
  Megaphone,
  PlayCircle,
  PlaySquare,
  Radio,
  Sparkles,
  User,
} from "lucide-react";
import { collection, getDocs, query, where } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type {
  AnnouncementItem,
  BatchItem,
  ChapterNode,
  LiveSessionNode,
  NewChapterAlertItem,
  SubjectNode,
} from "@/lib/types";
import { formatIstDateTime, matchesGoalFilter } from "@/lib/utils";
import { BatchCard } from "@/components/BatchCard";
import { Badge, Button, Card, SectionHeader, SkeletonGrid } from "@/components/ui";

export default function HomePage() {
  const {
    user,
    profile,
    enrollments,
    selectedCategory,
    selectedGoalLabel,
    setGoalModalOpen,
    isConfigured,
  } = useApp();

  const [batches, setBatches] = useState<BatchItem[]>([]);
  const [announcements, setAnnouncements] = useState<AnnouncementItem[]>([]);
  const [liveNow, setLiveNow] = useState<Array<LiveSessionNode & { batchTitle: string }>>([]);
  const [newChapters, setNewChapters] = useState<NewChapterAlertItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }

    const load = async () => {
      setLoading(true);
      try {
        const [bSnap, aSnap] = await Promise.all([
          getDocs(collection(db, "batches")),
          getDocs(collection(db, "announcements")),
        ]);

        const batchRows = bSnap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<BatchItem, "id">) }))
          .filter((b) => b.isEnabled !== false);
        setBatches(batchRows);

        const now = Date.now();
        const noticeRows = aSnap.docs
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
        setAnnouncements(noticeRows.slice(0, 4));

        // Fetch LIVE sessions across top active batches
        const subset = batchRows.slice(0, 8);
        const liveResults = await Promise.all(
          subset.map(async (b) => {
            try {
              const sSnap = await getDocs(
                query(
                  collection(db, "batches", b.id, "live_sessions"),
                  where("status", "==", "LIVE")
                )
              );
              return sSnap.docs.map((d) => ({
                id: d.id,
                ...(d.data() as Omit<LiveSessionNode, "id">),
                batchTitle: b.title,
              }));
            } catch {
              return [];
            }
          })
        );
        setLiveNow(liveResults.flat());

        // Check New Chapter Alerts across enrolled batches (or first 2 batches for guests)
        const targetBatchIds =
          enrollments.length > 0
            ? enrollments.filter((e) => e.itemType === "COURSE").map((e) => e.itemId).slice(0, 4)
            : batchRows.slice(0, 2).map((b) => b.id);

        const alertRows: NewChapterAlertItem[] = [];
        await Promise.all(
          targetBatchIds.map(async (bid) => {
            const batch = batchRows.find((b) => b.id === bid);
            if (!batch) return;
            try {
              const subSnap = await getDocs(collection(db, "batches", bid, "subjects"));
              const subjects = subSnap.docs.map((d) => ({
                id: d.id,
                ...(d.data() as Omit<SubjectNode, "id">),
              }));
              await Promise.all(
                subjects.slice(0, 4).map(async (sub) => {
                  const chSnap = await getDocs(
                    collection(db, "batches", bid, "subjects", sub.id, "chapters")
                  );
                  chSnap.docs.forEach((cd) => {
                    const ch = { id: cd.id, ...(cd.data() as Omit<ChapterNode, "id">) };
                    if (ch.isNew) {
                      alertRows.push({
                        batchId: bid,
                        batchTitle: batch.title,
                        subjectId: sub.id,
                        subjectTitle: sub.title,
                        chapter: ch,
                      });
                    }
                  });
                })
              );
            } catch {
              // skip silently
            }
          })
        );
        setNewChapters(alertRows.slice(0, 4));
      } catch (err) {
        console.warn("Home catalog fetch failed:", err);
      } finally {
        setLoading(false);
      }
    };

    void load();
  }, [enrollments]);

  const filteredBatches = useMemo(() => {
    const matched = batches.filter((b) =>
      matchesGoalFilter(selectedCategory, selectedGoalLabel, {
        classTag: b.classTag,
        title: b.title,
        goalTags: b.goalTags,
      })
    );
    return (matched.length > 0 ? matched : batches).slice(0, 6);
  }, [batches, selectedCategory, selectedGoalLabel]);

  const continueEnrollment = useMemo(() => {
    return [...enrollments]
      .filter((e) => e.itemType === "COURSE")
      .sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0))[0];
  }, [enrollments]);

  const goalLabel =
    selectedGoalLabel || (selectedCategory === "All" ? "All Exams" : selectedCategory);

  return (
    <div className="space-y-8 animate-fade-up">
      {!isConfigured && (
        <Card className="border-warning/35 bg-warning-soft text-warning text-sm font-semibold">
          Firebase config missing in <code className="font-mono">student-web/.env.local</code>.
          Copy <code className="font-mono">.env.example</code> and add your Firebase Web App keys
          to load live batches, notes, and sign-in.
        </Card>
      )}

      {/* Hero Banner (Meta Astryx airy academic canvas) */}
      <section className="rounded-panel border border-border-strong bg-card astryx-hero-grid p-6 sm:p-8 lg:p-10">
        <div className="max-w-3xl space-y-4">
          <div className="flex flex-wrap items-center gap-2">
            <Badge tone="brand">
              <Sparkles className="w-3 h-3" /> Synced with Android App
            </Badge>
            <button
              onClick={() => setGoalModalOpen(true)}
              className="inline-flex items-center gap-1 h-7 px-3 rounded-full bg-card border border-border-strong text-xs font-extrabold text-ink hover:border-brand transition"
            >
              Goal: {goalLabel} <ChevronDown className="w-3.5 h-3.5 text-muted" />
            </button>
          </div>

          <h1 className="text-3xl sm:text-4xl lg:text-5xl font-extrabold tracking-tight text-ink leading-[1.12]">
            {user
              ? `Welcome back, ${(profile?.displayName || user.displayName || "Student").split(" ")[0]}.`
              : "Study smarter across phone & web."}
          </h1>
          <p className="text-sm sm:text-base text-slate max-w-2xl leading-relaxed">
            Live classes, structured chapters, handwritten PDF notes, and bilingual Hindi/English
            MCQ mock tests — all synced in real time with your DevSam Academy account.
          </p>

          <div className="flex flex-wrap items-center gap-2.5 pt-1">
            <Link href="/batches">
              <Button variant="primary" size="lg">
                Explore Batches <ArrowRight className="w-4 h-4" />
              </Button>
            </Link>
            <Link href="/notes">
              <Button variant="secondary" size="lg">
                <FileText className="w-4 h-4" /> Notes Store
              </Button>
            </Link>
          </div>
        </div>
      </section>

      {/* Live Now + Continue Learning */}
      {(liveNow.length > 0 || continueEnrollment) && (
        <section className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {liveNow.length > 0 && (
            <Card className="border-danger/30 bg-danger-soft/30 space-y-3">
              <div className="flex items-center justify-between">
                <Badge tone="danger">
                  <Radio className="w-3 h-3 animate-pulse" /> Live Now ({liveNow.length})
                </Badge>
                <Link
                  href={`/classroom/${liveNow[0].batchId}?tab=live`}
                  className="text-xs font-extrabold text-danger hover:underline"
                >
                  Watch Live →
                </Link>
              </div>
              <div>
                <h3 className="text-base font-extrabold text-ink">{liveNow[0].title}</h3>
                <p className="text-xs text-slate mt-0.5">
                  {liveNow[0].batchTitle}
                  {liveNow[0].subjectName ? ` • ${liveNow[0].subjectName}` : ""}
                  {liveNow[0].teacherName ? ` • ${liveNow[0].teacherName}` : ""}
                </p>
              </div>
            </Card>
          )}

          {continueEnrollment && (
            <Card className="border-brand/30 bg-brand-soft/35 space-y-3">
              <div className="flex items-center justify-between">
                <Badge tone="brand">
                  <PlayCircle className="w-3 h-3" /> Continue Learning
                </Badge>
                <span className="text-xs font-extrabold text-brand tabular-nums">
                  {continueEnrollment.progressPercent || 0}% done
                </span>
              </div>
              <div>
                <h3 className="text-base font-extrabold text-ink">{continueEnrollment.title}</h3>
                <div className="w-full h-2 rounded-full bg-card border border-border overflow-hidden mt-2">
                  <div
                    className="h-full bg-brand rounded-full transition-all"
                    style={{ width: `${Math.min(100, continueEnrollment.progressPercent || 0)}%` }}
                  />
                </div>
              </div>
              <Link
                href={`/classroom/${continueEnrollment.itemId}`}
                className="inline-flex items-center gap-1.5 text-xs font-extrabold text-brand hover:underline"
              >
                Resume Classroom <ArrowRight className="w-3.5 h-3.5" />
              </Link>
            </Card>
          )}
        </section>
      )}

      {/* Quick Grid (6 Astryx tiles) */}
      <section>
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
          {[
            { href: "/batches", label: "All Batches", sub: "Boards & Target", icon: Layers },
            { href: "/classroom", label: "My Classes", sub: "Videos & DPPs", icon: PlaySquare },
            { href: "/notes", label: "Notes Store", sub: "PDF & Images", icon: FileText },
            { href: "/courses", label: "Courses", sub: "Featured packs", icon: BookOpen },
            { href: "/announcements", label: "Notices", sub: "Latest alerts", icon: Megaphone },
            { href: "/profile", label: "Profile", sub: "Streak & Orders", icon: User },
          ].map((tile) => {
            const Icon = tile.icon;
            return (
              <Link
                key={tile.href}
                href={tile.href}
                className="press-scale rounded-card border border-border-strong bg-card hover:border-brand/50 p-4 flex flex-col gap-2"
              >
                <div className="w-10 h-10 rounded-input bg-well text-brand flex items-center justify-center">
                  <Icon className="w-5 h-5" />
                </div>
                <div>
                  <p className="text-sm font-extrabold text-ink">{tile.label}</p>
                  <p className="text-[11px] text-muted">{tile.sub}</p>
                </div>
              </Link>
            );
          })}
        </div>
      </section>

      {/* New Chapter Alerts */}
      {newChapters.length > 0 && (
        <section>
          <SectionHeader
            title="New Chapter Alerts"
            subtitle="Recently added chapters marked NEW by faculty"
          />
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {newChapters.map((item) => (
              <Link
                key={`${item.batchId}_${item.chapter.id}`}
                href={`/classroom/${item.batchId}`}
                className="press-scale rounded-card border border-border-strong bg-card hover:border-success/50 p-4 flex items-center justify-between gap-3"
              >
                <div className="flex items-center gap-3 min-w-0">
                  <div className="w-10 h-10 rounded-input bg-success-soft text-success flex items-center justify-center shrink-0">
                    <BellRing className="w-5 h-5" />
                  </div>
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="text-sm font-extrabold text-ink truncate">
                        {item.chapter.title}
                      </p>
                      <Badge tone="success">NEW</Badge>
                    </div>
                    <p className="text-xs text-muted truncate">
                      {item.subjectTitle} • {item.batchTitle}
                    </p>
                  </div>
                </div>
                <ArrowRight className="w-4 h-4 text-muted shrink-0" />
              </Link>
            ))}
          </div>
        </section>
      )}

      {/* Featured Batches */}
      <section>
        <SectionHeader
          title={`Recommended Batches`}
          subtitle={
            selectedCategory === "All"
              ? "Hand-picked courses for Boards, JEE/NEET & College"
              : `Filtered for ${goalLabel}`
          }
          action={
            <Link href="/batches" className="text-xs font-extrabold text-brand hover:underline">
              View all ({batches.length}) →
            </Link>
          }
        />
        {loading ? (
          <SkeletonGrid count={3} />
        ) : filteredBatches.length === 0 ? (
          <Card className="py-10 text-center text-sm text-muted">
            No batches published yet. Check back soon!
          </Card>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
            {filteredBatches.map((batch) => (
              <BatchCard key={batch.id} batch={batch} />
            ))}
          </div>
        )}
      </section>

      {/* Latest Announcements */}
      {announcements.length > 0 && (
        <section>
          <SectionHeader
            title="Announcements"
            subtitle="Important updates & live schedules"
            action={
              <Link
                href="/announcements"
                className="text-xs font-extrabold text-brand hover:underline"
              >
                All notices →
              </Link>
            }
          />
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {announcements.map((a) => (
              <Card key={a.id} className="space-y-2">
                <div className="flex flex-wrap items-center gap-1.5">
                  {a.isPinned && <Badge tone="brand">Pinned</Badge>}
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
                <h3 className="text-base font-extrabold text-ink">{a.title}</h3>
                <p className="text-xs text-slate line-clamp-2">{a.message}</p>
                <p className="text-[11px] text-muted pt-1">
                  {a.authorName || "DevSam Academy"} •{" "}
                  {a.createdAtMillis ? formatIstDateTime(a.createdAtMillis) : a.postedLabel || ""}
                </p>
              </Card>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
