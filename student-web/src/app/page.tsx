"use client";

import React, { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import {
  ArrowRight,
  BellRing,
  Bookmark,
  BookOpen,
  ChevronDown,
  FileText,
  Flame,
  Gift,
  Layers,
  Megaphone,
  Play,
  PlayCircle,
  PlaySquare,
  Radio,
  Sparkles,
  Target,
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
import {
  getIstGreeting,
  getResumeEntry,
  SUPPORT_CONFIG,
  type PlaybackResumeEntry,
} from "@/lib/androidParity";
import { BatchCard } from "@/components/BatchCard";
import { Badge, Button, Card, Modal, SectionHeader, SkeletonGrid } from "@/components/ui";

interface HeroSlide {
  id: string;
  badge: string;
  title: string;
  subtitle: string;
  ctaLabel: string;
  ctaHref: string;
  image: string;
  toneClass: string;
}

export default function HomePage() {
  const {
    user,
    profile,
    enrollments,
    bookmarks,
    selectedCategory,
    selectedGoalLabel,
    setGoalModalOpen,
    isConfigured,
  } = useApp();

  const [batches, setBatches] = useState<BatchItem[]>([]);
  const [announcements, setAnnouncements] = useState<AnnouncementItem[]>([]);
  const [liveNow, setLiveNow] = useState<Array<LiveSessionNode & { batchTitle: string }>>([]);
  const [newChapters, setNewChapters] = useState<NewChapterAlertItem[]>([]);
  const [resumeEntry, setResumeEntry] = useState<PlaybackResumeEntry | null>(null);
  const [loading, setLoading] = useState(true);
  const [fetchError, setFetchError] = useState<string | null>(null);
  const [reloadTick, setReloadTick] = useState(0);

  const [slideIdx, setSlideIdx] = useState(0);
  const [pauseCarousel, setPauseCarousel] = useState(false);
  const [streakOpen, setStreakOpen] = useState(false);

  useEffect(() => {
    setResumeEntry(getResumeEntry());
  }, []);

  useEffect(() => {
    const db = getClientDb();
    if (!db) {
      setLoading(false);
      return;
    }

    const load = async () => {
      setLoading(true);
      setFetchError(null);
      try {
        const [bSnap, aSnap] = await Promise.all([
          getDocs(collection(db, "batches")),
          getDocs(collection(db, "announcements")),
        ]);

        const batchRows = bSnap.docs
          .map((d) => {
            const data = d.data() as Partial<BatchItem>;
            return {
              ...data,
              id: d.id,
              title: typeof data.title === "string" && data.title.trim() ? data.title : d.id,
              isEnabled: data.isEnabled !== false,
            } as BatchItem;
          })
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
              // ignore non-critical alert failures
            }
          })
        );
        setNewChapters(alertRows.slice(0, 4));
      } catch (err) {
        const msg =
          err instanceof Error
            ? err.message
            : "Unable to load live catalog data from the database.";
        setFetchError(msg);
      } finally {
        setLoading(false);
      }
    };

    void load();
  }, [enrollments, reloadTick]);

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

  const firstDemoBatch = useMemo(
    () => filteredBatches.find((b) => (b.demoVideos || []).length > 0) || filteredBatches[0],
    [filteredBatches]
  );

  const heroSlides: HeroSlide[] = useMemo(
    () => [
      {
        id: "hero_study",
        badge: "LIVE BATCHES 2027",
        title: "Clear concepts. Score your best.",
        subtitle: "Structured live classes, crisp handwritten notes & weekly mock tests synced to your phone.",
        ctaLabel: "Explore Batches",
        ctaHref: "/batches",
        image: "/images/hero-study.jpg",
        toneClass: "bg-brand text-white",
      },
      {
        id: "hero_focus",
        badge: "FREE DEMO CLASSES",
        title: "Study calm, stay consistent.",
        subtitle: "Watch teacher demos and full syllabus breakdowns before enrolling in any batch.",
        ctaLabel: "Watch Demos",
        ctaHref: firstDemoBatch ? `/batches/${firstDemoBatch.id}` : "/batches",
        image: "/images/hero-focus.jpg",
        toneClass: "bg-success text-white",
      },
    ],
    [firstDemoBatch]
  );

  useEffect(() => {
    if (pauseCarousel) return;
    const timer = window.setInterval(() => {
      setSlideIdx((prev) => (prev + 1) % heroSlides.length);
    }, 5200);
    return () => window.clearInterval(timer);
  }, [pauseCarousel, heroSlides.length]);

  const continueEnrollment = useMemo(() => {
    return [...enrollments]
      .filter((e) => e.itemType === "COURSE")
      .sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0))[0];
  }, [enrollments]);

  const activeSlide = heroSlides[slideIdx];
  const goalLabel = selectedGoalLabel || (selectedCategory === "All" ? "All Exams" : selectedCategory);
  const firstName = (profile?.displayName || user?.displayName || "Student").trim().split(" ")[0];
  const greeting = useMemo(() => getIstGreeting(), []);
  const streakCount = profile?.streakDays || (user ? 1 : 0);

  return (
    <div className="space-y-7 astryx-home-atmosphere animate-fade-up">
      {!isConfigured && (
        <Card className="border-warning/35 bg-warning-soft text-warning text-sm font-semibold">
          Firebase config missing in <code className="font-mono">student-web/.env.local</code>.
          Add your Firebase Web App keys to load live batches, notes, and sign-in.
        </Card>
      )}

      {/* 1. Android HomeTopBar + Scroll-Away Goal Switcher */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <p className="text-xs font-bold uppercase tracking-wider text-muted">
            {greeting}
          </p>
          <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight text-ink">
            {user ? `Hi, ${firstName} 👋` : "Welcome to DevSam Academy"}
          </h1>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => setGoalModalOpen(true)}
            className="press-scale inline-flex items-center gap-1.5 h-10 px-3.5 rounded-full bg-card border border-border-strong text-xs font-extrabold text-ink hover:border-brand/50"
          >
            <Target className="w-3.5 h-3.5 text-brand" />
            <span>{goalLabel}</span>
            <ChevronDown className="w-3.5 h-3.5 text-muted" />
          </button>

          <button
            type="button"
            onClick={() => setStreakOpen(true)}
            className="press-scale inline-flex items-center gap-1.5 h-10 px-3.5 rounded-full bg-pastel-amber-bg text-pastel-amber-fg border border-warning/20 text-xs font-extrabold tabular-nums"
          >
            <Flame className="w-4 h-4" />
            <span>{streakCount > 0 ? `${streakCount}d Streak` : "Daily Streak"}</span>
          </button>
        </div>
      </div>

      {/* 2. Android 2-Slide Auto-Swipeable Hero Carousel (Real Artwork) */}
      <section
        onMouseEnter={() => setPauseCarousel(true)}
        onMouseLeave={() => setPauseCarousel(false)}
        className="rounded-panel border border-border-strong bg-card overflow-hidden"
      >
        <div className="grid grid-cols-1 lg:grid-cols-12 items-center">
          <div className="lg:col-span-6 p-6 sm:p-8 lg:p-10 space-y-4">
            <span className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[11px] font-extrabold uppercase tracking-wider ${activeSlide.toneClass}`}>
              <Sparkles className="w-3 h-3" /> {activeSlide.badge}
            </span>
            <h2 className="text-3xl sm:text-4xl font-extrabold tracking-tight text-ink leading-[1.12]">
              {activeSlide.title}
            </h2>
            <p className="text-sm sm:text-base text-slate max-w-lg leading-relaxed">
              {activeSlide.subtitle}
            </p>
            <div className="flex flex-wrap items-center gap-3 pt-1">
              <Link href={activeSlide.ctaHref}>
                <Button variant="dark" size="lg">
                  {activeSlide.ctaLabel} <ArrowRight className="w-4 h-4" />
                </Button>
              </Link>
              <Link href="/notes">
                <Button variant="secondary" size="lg">
                  <FileText className="w-4 h-4 text-teal" /> Free Notes
                </Button>
              </Link>
            </div>
            {/* Carousel dots */}
            <div className="flex items-center gap-2 pt-2">
              {heroSlides.map((s, idx) => (
                <button
                  key={s.id}
                  type="button"
                  aria-label={`Show slide ${idx + 1}`}
                  onClick={() => setSlideIdx(idx)}
                  className={`h-2 rounded-full transition-all ${
                    idx === slideIdx ? "w-7 bg-brand" : "w-2 bg-border-strong hover:bg-muted"
                  }`}
                />
              ))}
            </div>
          </div>

          <div className="lg:col-span-6 relative aspect-[16/10] lg:aspect-auto lg:h-[360px] bg-well overflow-hidden border-t lg:border-t-0 lg:border-l border-border">
            <img
              src={activeSlide.image}
              alt={activeSlide.title}
              className="w-full h-full object-cover transition-all duration-500"
            />
          </div>
        </div>
      </section>

      {/* 3. Android 4-Tile Warm Pastel Explore Grid */}
      <section className="grid grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4">
        {[
          {
            label: "Batches",
            sub: `${batches.length || 0} active courses`,
            href: "/batches",
            bg: "bg-pastel-lavender-bg border-violet/15",
            fg: "text-pastel-lavender-fg",
            icon: Layers,
          },
          {
            label: "Notes Store",
            sub: "Free & PDF packs",
            href: "/notes",
            bg: "bg-pastel-teal-bg border-teal/15",
            fg: "text-pastel-teal-fg",
            icon: FileText,
          },
          {
            label: "My Classes",
            sub: user ? `${enrollments.length} enrolled` : "Classroom hub",
            href: "/classroom",
            bg: "bg-pastel-mint-bg border-success/15",
            fg: "text-pastel-mint-fg",
            icon: PlaySquare,
          },
          {
            label: "Saved",
            sub: user ? `${bookmarks.length} bookmarked` : "Bookmarks",
            href: "/classroom?tab=saved",
            bg: "bg-pastel-amber-bg border-warning/15",
            fg: "text-pastel-amber-fg",
            icon: Bookmark,
          },
        ].map((tile) => {
          const Icon = tile.icon;
          return (
            <Link
              key={tile.label}
              href={tile.href}
              className={`press-scale rounded-card border p-4 sm:p-5 flex items-center gap-3.5 ${tile.bg}`}
            >
              <div className={`w-11 h-11 rounded-input bg-card/85 flex items-center justify-center shrink-0 border border-card ${tile.fg}`}>
                <Icon className="w-5 h-5" />
              </div>
              <div className="min-w-0">
                <p className={`text-sm sm:text-base font-extrabold leading-tight ${tile.fg}`}>
                  {tile.label}
                </p>
                <p className="text-[11px] font-semibold text-slate/80 truncate mt-0.5">
                  {tile.sub}
                </p>
              </div>
            </Link>
          );
        })}
      </section>

      {/* 4. Resume Watching + Enrolled Progress + Live Now */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        {resumeEntry && (
          <Card className="flex items-center justify-between gap-4 border-brand/30 bg-brand-soft/45">
            <div className="flex items-center gap-3.5 min-w-0">
              <div className="w-11 h-11 rounded-input bg-brand text-white flex items-center justify-center shrink-0">
                <Play className="w-5 h-5 fill-current" />
              </div>
              <div className="min-w-0">
                <Badge tone="brand">Resume Lecture</Badge>
                <p className="text-sm font-extrabold text-ink truncate mt-1">
                  {resumeEntry.lectureTitle}
                </p>
                <p className="text-xs text-muted truncate">{resumeEntry.batchTitle}</p>
              </div>
            </div>
            <Link href={`/classroom/${resumeEntry.batchId}`} className="shrink-0">
              <Button variant="primary" size="sm">
                Resume <ArrowRight className="w-3.5 h-3.5" />
              </Button>
            </Link>
          </Card>
        )}

        {continueEnrollment && (
          <Card className="flex flex-col justify-between gap-3">
            <div className="flex items-center justify-between gap-3">
              <div className="min-w-0">
                <Badge tone="success">Active Batch</Badge>
                <h3 className="text-base font-extrabold text-ink truncate mt-1">
                  {continueEnrollment.title}
                </h3>
              </div>
              <Link href={`/classroom/${continueEnrollment.itemId}`} className="shrink-0">
                <Button variant="dark" size="sm">
                  Study <ArrowRight className="w-3.5 h-3.5" />
                </Button>
              </Link>
            </div>
            <div>
              <div className="flex items-center justify-between text-xs font-bold text-muted mb-1.5 tabular-nums">
                <span>{(continueEnrollment.completedLessonIds || []).length} lessons completed</span>
                <span className="text-ink">{continueEnrollment.progressPercent || 0}%</span>
              </div>
              <div className="h-2 w-full rounded-full bg-well overflow-hidden">
                <div
                  className="h-full bg-success rounded-full transition-all"
                  style={{ width: `${Math.min(100, continueEnrollment.progressPercent || 0)}%` }}
                />
              </div>
            </div>
          </Card>
        )}
      </div>

      {/* Live Now Strip */}
      {liveNow.length > 0 && (
        <section className="space-y-3">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-danger animate-pulse" />
            <h2 className="text-lg font-extrabold text-ink">Live Classes Happening Now</h2>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {liveNow.slice(0, 4).map((session) => (
              <Link
                key={session.id}
                href={`/classroom/${session.batchId}`}
                className="press-scale rounded-panel border border-danger/35 bg-danger-soft/60 p-4 flex items-center justify-between gap-4 hover:border-danger"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <Badge tone="danger">
                      <Radio className="w-3 h-3" /> LIVE
                    </Badge>
                    <span className="text-xs font-bold text-muted truncate">
                      {session.batchTitle}
                    </span>
                  </div>
                  <p className="text-base font-extrabold text-ink mt-1 truncate">{session.title}</p>
                  <p className="text-xs text-slate mt-0.5">{session.teacherName}</p>
                </div>
                <PlayCircle className="w-9 h-9 text-danger shrink-0" />
              </Link>
            ))}
          </div>
        </section>
      )}

      {/* New Chapter Alerts */}
      {newChapters.length > 0 && (
        <section>
          <Card className="bg-success-soft/45 border-success/25 space-y-3">
            <div className="flex items-center gap-2">
              <BellRing className="w-4 h-4 text-success" />
              <h2 className="text-sm font-extrabold uppercase tracking-wider text-success">
                New Chapters Released
              </h2>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              {newChapters.map((item) => (
                <Link
                  key={`${item.batchId}_${item.subjectId}_${item.chapter.id}`}
                  href={`/classroom/${item.batchId}`}
                  className="rounded-input bg-card border border-border px-3.5 py-2.5 flex items-center justify-between gap-2 hover:border-success"
                >
                  <div className="min-w-0">
                    <p className="text-sm font-extrabold text-ink truncate">
                      {item.chapter.title}
                    </p>
                    <p className="text-[11px] text-muted truncate">
                      {item.batchTitle} • {item.subjectTitle}
                    </p>
                  </div>
                  <Badge tone="success">NEW</Badge>
                </Link>
              ))}
            </div>
          </Card>
        </section>
      )}

      {/* 5. Goal-Scored Top Batches */}
      <section>
        <SectionHeader
          title={`Top Batches for ${goalLabel}`}
          subtitle="Ranked by your exam goal with authentic live & recorded classroom access."
          action={
            <Link
              href="/batches"
              className="text-sm font-extrabold text-brand hover:underline inline-flex items-center gap-1"
            >
              View All <ArrowRight className="w-4 h-4" />
            </Link>
          }
        />
        {loading ? (
          <SkeletonGrid count={3} />
        ) : fetchError ? (
          <Card className="py-8 px-6 text-center space-y-3 border-danger/35 bg-danger-soft/45">
            <p className="text-sm font-extrabold text-danger">Failed to load batches</p>
            <p className="text-xs text-slate break-words max-w-lg mx-auto">{fetchError}</p>
            <Button variant="secondary" size="sm" onClick={() => setReloadTick((n) => n + 1)}>
              Retry
            </Button>
          </Card>
        ) : filteredBatches.length === 0 ? (
          <Card className="py-10 text-center text-sm text-muted">
            No batches are currently available in the database.
          </Card>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
            {filteredBatches.map((b) => (
              <BatchCard key={b.id} batch={b} />
            ))}
          </div>
        )}
      </section>

      {/* 6. Refer & Save Banner (Real Android Referral Artwork) */}
      <section className="rounded-panel border border-border-strong bg-card overflow-hidden grid grid-cols-1 md:grid-cols-12 items-center">
        <div className="md:col-span-7 p-6 sm:p-8 space-y-3">
          <Badge tone="brand">
            <Gift className="w-3 h-3" /> Refer & Save
          </Badge>
          <h2 className="text-2xl font-extrabold text-ink">
            Invite friends & save up to {SUPPORT_CONFIG.referralDiscountPercent}%
          </h2>
          <p className="text-sm text-slate max-w-md">
            Share your personal referral code from your Profile so classmates unlock instant checkout savings.
          </p>
          <Link href="/profile" className="inline-block pt-1">
            <Button variant="primary">
              Get My Referral Code <ArrowRight className="w-4 h-4" />
            </Button>
          </Link>
        </div>
        <div className="md:col-span-5 h-48 md:h-full bg-well overflow-hidden border-t md:border-t-0 md:border-l border-border">
          <img
            src="/images/banner-refer.jpg"
            alt="Refer and Save"
            className="w-full h-full object-cover"
          />
        </div>
      </section>

      {/* 7. Latest Announcements */}
      {announcements.length > 0 && (
        <section>
          <SectionHeader
            title="Announcements & Alerts"
            subtitle="Important batch updates, exam schedules, and offers."
            action={
              <Link
                href="/announcements"
                className="text-sm font-extrabold text-brand hover:underline inline-flex items-center gap-1"
              >
                All Notices <ArrowRight className="w-4 h-4" />
              </Link>
            }
          />
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {announcements.map((a) => (
              <Card key={a.id} className="space-y-1.5">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5">
                    {a.isPinned && <Badge tone="warning">Pinned</Badge>}
                    <Badge tone="neutral">{a.targetAudience || "ALL"}</Badge>
                  </div>
                  <span className="text-[11px] font-semibold text-muted">
                    {a.createdAtMillis ? formatIstDateTime(a.createdAtMillis) : ""}
                  </span>
                </div>
                <h3 className="text-base font-extrabold text-ink flex items-center gap-1.5">
                  <Megaphone className="w-4 h-4 text-brand shrink-0" />
                  <span className="truncate">{a.title}</span>
                </h3>
                <p className="text-sm text-slate line-clamp-2">{a.message}</p>
              </Card>
            ))}
          </div>
        </section>
      )}

      {/* Streak Progress Modal */}
      <Modal
        open={streakOpen}
        onClose={() => setStreakOpen(false)}
        title="Daily Study Streak"
        subtitle="Stay consistent every day on Android or Web"
        maxWidth="max-w-sm"
      >
        <div className="text-center space-y-4 py-2">
          <div className="w-16 h-16 rounded-2xl bg-pastel-amber-bg text-pastel-amber-fg flex items-center justify-center mx-auto border border-warning/25">
            <Flame className="w-8 h-8" />
          </div>
          <div>
            <p className="text-4xl font-extrabold text-ink tabular-nums">
              {streakCount} Day{streakCount === 1 ? "" : "s"}
            </p>
            <p className="text-sm text-slate mt-1">
              {user
                ? "Your streak syncs automatically whenever you study on phone or website."
                : "Sign in with Google to start tracking and syncing your daily study streak!"}
            </p>
          </div>
          <Link href={user ? "/classroom" : "/profile"} onClick={() => setStreakOpen(false)}>
            <Button variant="primary" className="w-full">
              <BookOpen className="w-4 h-4" />
              {user ? "Open My Classes" : "Sign In & Start Streak"}
            </Button>
          </Link>
        </div>
      </Modal>
    </div>
  );
}
