"use client";

import React, { Suspense, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import {
  ArrowLeft,
  BookOpen,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  ClipboardList,
  ExternalLink,
  FileText,
  Lock,
  PlayCircle,
  Radio,
  Trophy,
} from "lucide-react";
import {
  collection,
  doc,
  getDoc,
  getDocs,
  serverTimestamp,
  setDoc,
} from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type {
  BatchItem,
  ChapterNode,
  LectureNode,
  LiveSessionNode,
  SubjectNode,
  TestAttemptRecord,
  TestPaper,
} from "@/lib/types";
import {
  extractYoutubeId,
  formatDuration,
  formatIstDateTime,
  formatMarks,
  isSafeHttpUrl,
  youtubeEmbedUrl,
} from "@/lib/utils";
import { saveResumeEntry } from "@/lib/androidParity";
import { Badge, Button, Card, EmptyState } from "@/components/ui";

function BatchClassroomContent() {
  const params = useParams<{ batchId: string }>();
  const searchParams = useSearchParams();
  const router = useRouter();
  const playerRef = useRef<HTMLDivElement | null>(null);
  const { user, isEnrolled, getEnrollment, openAuthModal, toast } = useApp();

  const batchId = params?.batchId || "";
  const initialTab = searchParams?.get("tab") === "live"
    ? "live"
    : searchParams?.get("tab") === "tests"
    ? "tests"
    : "syllabus";

  const [tab, setTab] = useState<"syllabus" | "live" | "tests">(initialTab);
  const [batch, setBatch] = useState<BatchItem | null>(null);
  const [subjects, setSubjects] = useState<SubjectNode[]>([]);
  const [chapters, setChapters] = useState<ChapterNode[]>([]);
  const [lectures, setLectures] = useState<LectureNode[]>([]);
  const [liveSessions, setLiveSessions] = useState<LiveSessionNode[]>([]);
  const [tests, setTests] = useState<TestPaper[]>([]);
  const [attempts, setAttempts] = useState<TestAttemptRecord[]>([]);

  const [activeSubjectId, setActiveSubjectId] = useState<string>("");
  const [activeChapterId, setActiveChapterId] = useState<string>("");
  const [activeLecture, setActiveLecture] = useState<LectureNode | null>(null);
  const [activeLive, setActiveLive] = useState<LiveSessionNode | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadingLectures, setLoadingLectures] = useState(false);

  const enrolled = isEnrolled(batchId);
  const enrollment = getEnrollment(batchId);
  const completedLessons = useMemo(
    () => new Set(enrollment?.completedLessonIds || []),
    [enrollment]
  );

  // Load batch + subjects + live sessions (+ tests/attempts if signed in)
  useEffect(() => {
    const db = getClientDb();
    if (!db || !batchId) {
      setLoading(false);
      return;
    }

    const load = async () => {
      setLoading(true);
      try {
        const [bSnap, subSnap, liveSnap] = await Promise.all([
          getDoc(doc(db, "batches", batchId)),
          getDocs(collection(db, "batches", batchId, "subjects")),
          getDocs(collection(db, "batches", batchId, "live_sessions")),
        ]);

        if (bSnap.exists()) {
          setBatch({ id: bSnap.id, ...(bSnap.data() as Omit<BatchItem, "id">) });
        }

        const subRows = subSnap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<SubjectNode, "id">) }))
          .sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0));
        setSubjects(subRows);
        if (subRows.length > 0 && !activeSubjectId) {
          setActiveSubjectId(subRows[0].id);
        }

        const liveRows = liveSnap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<LiveSessionNode, "id">) }))
          .sort((a, b) => {
            const rank = (s: string) => (s === "LIVE" ? 0 : s === "UPCOMING" ? 1 : 2);
            return rank(a.status) - rank(b.status) || (b.scheduledStartMillis || 0) - (a.scheduledStartMillis || 0);
          });
        setLiveSessions(liveRows);
        if (liveRows.length > 0) setActiveLive(liveRows[0]);

        if (user) {
          const [tSnap, aSnap] = await Promise.all([
            getDocs(collection(db, "batches", batchId, "tests")),
            getDocs(collection(db, "users", user.uid, "test_attempts")),
          ]);
          const tRows = tSnap.docs
            .map((d) => ({ id: d.id, ...(d.data() as Omit<TestPaper, "id">) }))
            .sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0));
          setTests(tRows);
          setAttempts(
            aSnap.docs
              .map((d) => ({ id: d.id, ...(d.data() as Omit<TestAttemptRecord, "id">) }))
              .filter((a) => a.batchId === batchId)
          );
        }
      } catch (err) {
        console.warn("Classroom load failed:", err);
      } finally {
        setLoading(false);
      }
    };

    void load();
  }, [batchId, user]);

  // Load chapters when active subject changes
  useEffect(() => {
    const db = getClientDb();
    if (!db || !batchId || !activeSubjectId) {
      setChapters([]);
      setActiveChapterId("");
      return;
    }
    getDocs(collection(db, "batches", batchId, "subjects", activeSubjectId, "chapters")).then(
      (snap) => {
        const rows = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<ChapterNode, "id">) }))
          .sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0));
        setChapters(rows);
        setActiveChapterId(rows[0]?.id || "");
      }
    );
  }, [batchId, activeSubjectId]);

  // Load lectures when signed in & chapter changes (lectures are auth-gated in Firestore rules)
  useEffect(() => {
    const db = getClientDb();
    if (!db || !user || !batchId || !activeSubjectId || !activeChapterId) {
      setLectures([]);
      setActiveLecture(null);
      return;
    }
    setLoadingLectures(true);
    getDocs(
      collection(
        db,
        "batches",
        batchId,
        "subjects",
        activeSubjectId,
        "chapters",
        activeChapterId,
        "lectures"
      )
    )
      .then((snap) => {
        const rows = snap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<LectureNode, "id">) }))
          .sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0));
        setLectures(rows);
        setActiveLecture(rows[0] || null);
      })
      .finally(() => setLoadingLectures(false));
  }, [batchId, activeSubjectId, activeChapterId, user]);

  // Persist last-viewed lecture for Home "Resume Lecture" card
  useEffect(() => {
    if (!activeLecture || !batchId || !batch) return;
    if (!enrolled && !activeLecture.isFreePreview) return;
    const sub = subjects.find((s) => s.id === activeSubjectId);
    saveResumeEntry({
      batchId,
      batchTitle: batch.title,
      lectureId: activeLecture.id,
      lectureTitle: activeLecture.title,
      subjectName: sub?.title,
    });
  }, [activeLecture, batchId, batch, enrolled, subjects, activeSubjectId]);

  const handleToggleComplete = async (lec: LectureNode) => {
    if (!user || !enrolled) {
      toast("Enroll in this batch to save lesson progress.", "info");
      return;
    }
    const db = getClientDb();
    if (!db) return;
    const current = new Set(enrollment?.completedLessonIds || []);
    if (current.has(lec.id)) current.delete(lec.id);
    else current.add(lec.id);

    const updatedIds = Array.from(current);
    const totalEst = Math.max(
      subjects.reduce((acc, s) => acc + (s.lectureCount || 0), 0),
      updatedIds.length,
      1
    );
    const progressPercent = Math.min(100, Math.round((updatedIds.length / totalEst) * 100));

    try {
      await setDoc(
        doc(db, "users", user.uid, "enrollments", batchId),
        {
          completedLessonIds: updatedIds,
          lastLessonId: lec.id,
          progressPercent,
          updatedAt: serverTimestamp(),
        },
        { merge: true }
      );
      toast(current.has(lec.id) ? "Lesson marked complete!" : "Marked incomplete", "info");
    } catch (err) {
      toast(err instanceof Error ? err.message : "Could not save progress", "error");
    }
  };

  const bestScoreForTest = (testId: string) => {
    const matching = attempts.filter((a) => a.testId === testId);
    if (!matching.length) return null;
    return matching.reduce((best, cur) =>
      cur.percentScore > best.percentScore ? cur : best
    );
  };

  const activeLectureYtId = activeLecture
    ? extractYoutubeId(activeLecture.youtubeId, activeLecture.youtubeUrl)
    : "";
  const activeLiveYtId = activeLive
    ? extractYoutubeId(activeLive.youtubeId, activeLive.youtubeUrl)
    : "";

  const canWatchLecture = (lec: LectureNode) => enrolled || !!lec.isFreePreview;

  const activeLectureIdx = activeLecture
    ? lectures.findIndex((l) => l.id === activeLecture.id)
    : -1;

  const selectLectureAndScroll = (lec: LectureNode) => {
    setActiveLecture(lec);
    if (typeof window !== "undefined" && window.innerWidth < 1024 && playerRef.current) {
      playerRef.current.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  };

  if (loading) {
    return <Card className="py-16 text-center text-sm text-muted">Loading classroom…</Card>;
  }

  return (
    <div className="space-y-5 animate-fade-up">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="space-y-1">
          <Link
            href={enrolled ? "/classroom" : `/batches/${batchId}`}
            className="inline-flex items-center gap-1.5 text-xs font-bold text-slate hover:text-ink"
          >
            <ArrowLeft className="w-3.5 h-3.5" /> {enrolled ? "My Classes" : "Batch Details"}
          </Link>
          <div className="flex flex-wrap items-center gap-2">
            <h1 className="text-2xl font-extrabold text-ink">
              {batch?.title || "Batch Classroom"}
            </h1>
            {enrolled ? (
              <Badge tone="success">
                <CheckCircle2 className="w-3 h-3" /> Enrolled • {enrollment?.progressPercent || 0}%
              </Badge>
            ) : (
              <Badge tone="warning">
                <Lock className="w-3 h-3" /> Preview Mode
              </Badge>
            )}
          </div>
        </div>

        {!enrolled && (
          <Button
            variant="primary"
            onClick={() => {
              if (!user) {
                openAuthModal("Sign in with Google to enroll in this batch.", () => {
                  router.push(`/checkout/COURSE/${batchId}`);
                });
              } else {
                router.push(`/checkout/COURSE/${batchId}`);
              }
            }}
          >
            Enroll to Unlock All
          </Button>
        )}
      </div>

      {/* Tabs */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1">
        {[
          { id: "syllabus" as const, label: "Subjects & Lectures", icon: BookOpen },
          {
            id: "live" as const,
            label: `Live Classes (${liveSessions.filter((s) => s.status === "LIVE").length} Live)`,
            icon: Radio,
          },
          { id: "tests" as const, label: `MCQ Tests (${tests.length})`, icon: ClipboardList },
        ].map((t) => {
          const Icon = t.icon;
          const active = tab === t.id;
          return (
            <button
              key={t.id}
              onClick={() => setTab(t.id)}
              className={`h-10 px-4 rounded-input inline-flex items-center gap-2 text-xs font-extrabold border whitespace-nowrap transition ${
                active
                  ? "bg-ink text-card border-ink"
                  : "bg-card text-slate border-border-strong hover:bg-well"
              }`}
            >
              <Icon className="w-4 h-4" /> {t.label}
            </button>
          );
        })}
      </div>

      {/* SYLLABUS TAB */}
      {tab === "syllabus" && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
          {/* Left: Subject & Chapter Picker */}
          <div className="lg:col-span-4 space-y-4">
            <Card className="space-y-3">
              <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
                Subjects ({subjects.length})
              </p>
              {subjects.length === 0 ? (
                <p className="text-xs text-muted">No subjects added yet.</p>
              ) : (
                <div className="space-y-1.5">
                  {subjects.map((sub) => (
                    <button
                      key={sub.id}
                      onClick={() => setActiveSubjectId(sub.id)}
                      className={`w-full flex items-center justify-between gap-2 px-3 py-2.5 rounded-input border text-left transition ${
                        activeSubjectId === sub.id
                          ? "bg-brand-soft border-brand text-brand"
                          : "bg-canvas border-border hover:bg-well text-ink"
                      }`}
                    >
                      <div className="min-w-0">
                        <p className="text-sm font-extrabold truncate">{sub.title}</p>
                        <p className="text-[11px] text-muted tabular-nums">
                          {sub.chapterCount} ch • {sub.lectureCount} lectures
                        </p>
                      </div>
                    </button>
                  ))}
                </div>
              )}
            </Card>

            <Card className="space-y-3">
              <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
                Chapters ({chapters.length})
              </p>
              {chapters.length === 0 ? (
                <p className="text-xs text-muted">Select a subject to view chapters.</p>
              ) : (
                <div className="space-y-1.5">
                  {chapters.map((ch) => (
                    <button
                      key={ch.id}
                      onClick={() => setActiveChapterId(ch.id)}
                      className={`w-full flex items-center justify-between gap-2 px-3 py-2.5 rounded-input border text-left transition ${
                        activeChapterId === ch.id
                          ? "bg-ink text-card border-ink"
                          : "bg-canvas border-border hover:bg-well text-ink"
                      }`}
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5">
                          <p className="text-sm font-bold truncate">{ch.title}</p>
                          {ch.isNew && <Badge tone="success">NEW</Badge>}
                        </div>
                        <p
                          className={`text-[11px] tabular-nums ${
                            activeChapterId === ch.id ? "text-card/75" : "text-muted"
                          }`}
                        >
                          {ch.lectureCount} lectures • {ch.pdfCount} PDFs
                        </p>
                      </div>
                    </button>
                  ))}
                </div>
              )}
            </Card>
          </div>

          {/* Right: Inline Theater Video Player + Lecture List */}
          <div ref={playerRef} className="lg:col-span-8 space-y-4 scroll-mt-20">
            {!user ? (
              <EmptyState
                icon={<Lock className="w-6 h-6" />}
                title="Sign in to view lectures & PDFs"
                description="Guests can preview subjects and chapters. Sign in with Google to access lecture streams and free previews."
                action={
                  <Button
                    variant="dark"
                    onClick={() => openAuthModal("Sign in with Google to access lectures.")}
                  >
                    Sign in with Google
                  </Button>
                }
              />
            ) : loadingLectures ? (
              <Card className="py-12 text-center text-sm text-muted">Loading lectures…</Card>
            ) : lectures.length === 0 ? (
              <EmptyState
                icon={<PlayCircle className="w-6 h-6" />}
                title="No lectures in this chapter yet"
                description="Faculty will publish recorded videos and DPPs here shortly."
              />
            ) : (
              <>
                {activeLecture && (
                  <Card padded={false} className="overflow-hidden">
                    {canWatchLecture(activeLecture) && activeLectureYtId ? (
                      <div className="relative aspect-video w-full bg-black">
                        <iframe
                          src={youtubeEmbedUrl(activeLectureYtId)}
                          title={activeLecture.title}
                          className="w-full h-full"
                          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                          allowFullScreen
                        />
                      </div>
                    ) : (
                      <div className="aspect-video w-full bg-well flex flex-col items-center justify-center p-6 text-center gap-3">
                        <Lock className="w-10 h-10 text-warning" />
                        <p className="text-base font-extrabold text-ink">
                          Enroll to Unlock This Lecture
                        </p>
                        <Button
                          variant="primary"
                          onClick={() => router.push(`/checkout/COURSE/${batchId}`)}
                        >
                          Enroll Now
                        </Button>
                      </div>
                    )}

                    <div className="p-5 space-y-3">
                      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                        <div>
                          <div className="flex items-center gap-2 flex-wrap">
                            {activeLecture.isFreePreview && <Badge tone="success">Free Preview</Badge>}
                            {activeLecture.teacherName && (
                              <span className="text-xs font-bold text-muted">
                                {activeLecture.teacherName}
                              </span>
                            )}
                          </div>
                          <h2 className="text-lg font-extrabold text-ink mt-1">
                            {activeLecture.title}
                          </h2>
                        </div>
                        {enrolled && (
                          <Button
                            variant={completedLessons.has(activeLecture.id) ? "success" : "secondary"}
                            size="sm"
                            onClick={() => void handleToggleComplete(activeLecture)}
                          >
                            <CheckCircle2 className="w-4 h-4" />
                            {completedLessons.has(activeLecture.id)
                              ? "Completed"
                              : "Mark Complete"}
                          </Button>
                        )}
                      </div>

                      {activeLecture.description && (
                        <p className="text-sm text-slate">{activeLecture.description}</p>
                      )}

                      {canWatchLecture(activeLecture) &&
                        activeLecture.attachments &&
                        activeLecture.attachments.length > 0 && (
                          <div className="pt-2 border-t border-border">
                            <p className="text-xs font-extrabold uppercase tracking-wider text-muted mb-2">
                              Class Notes & DPPs
                            </p>
                            <div className="flex flex-wrap gap-2">
                              {activeLecture.attachments
                                .filter((a) => isSafeHttpUrl(a.url))
                                .map((a, idx) => (
                                  <a
                                    key={idx}
                                    href={a.url}
                                    target="_blank"
                                    rel="noopener noreferrer"
                                    className="inline-flex items-center gap-1.5 h-9 px-3 rounded-lg border border-border-strong bg-canvas hover:border-brand text-xs font-bold text-ink"
                                  >
                                    <FileText className="w-3.5 h-3.5 text-brand" />
                                    {a.title}
                                    <ExternalLink className="w-3 h-3 text-muted" />
                                  </a>
                                ))}
                            </div>
                          </div>
                        )}
                      {lectures.length > 1 && activeLectureIdx >= 0 && (
                        <div className="flex items-center justify-between gap-2 pt-3 border-t border-border">
                          <Button
                            variant="secondary"
                            size="sm"
                            disabled={activeLectureIdx <= 0}
                            onClick={() => selectLectureAndScroll(lectures[activeLectureIdx - 1])}
                          >
                            <ChevronLeft className="w-4 h-4" /> Previous
                          </Button>
                          <span className="text-[11px] font-bold text-muted tabular-nums">
                            {activeLectureIdx + 1} / {lectures.length}
                          </span>
                          <Button
                            variant="secondary"
                            size="sm"
                            disabled={activeLectureIdx >= lectures.length - 1}
                            onClick={() => selectLectureAndScroll(lectures[activeLectureIdx + 1])}
                          >
                            Next <ChevronRight className="w-4 h-4" />
                          </Button>
                        </div>
                      )}
                    </div>
                  </Card>
                )}

                <Card className="space-y-2">
                  <p className="text-xs font-extrabold uppercase tracking-wider text-muted mb-1">
                    Chapter Lectures ({lectures.length})
                  </p>
                  <div className="divide-y divide-border">
                    {lectures.map((lec, idx) => {
                      const isCurrent = activeLecture?.id === lec.id;
                      const done = completedLessons.has(lec.id);
                      const unlocked = canWatchLecture(lec);
                      return (
                        <button
                          key={lec.id}
                          onClick={() => selectLectureAndScroll(lec)}
                          className={`w-full py-3 px-2 rounded-lg flex items-center justify-between gap-3 text-left transition ${
                            isCurrent ? "bg-brand-soft/60" : "hover:bg-well/60"
                          }`}
                        >
                          <div className="flex items-center gap-3 min-w-0">
                            <div
                              className={`w-9 h-9 rounded-full flex items-center justify-center shrink-0 text-xs font-extrabold ${
                                done
                                  ? "bg-success-soft text-success"
                                  : unlocked
                                  ? "bg-brand-soft text-brand"
                                  : "bg-well text-muted"
                              }`}
                            >
                              {done ? (
                                <CheckCircle2 className="w-4 h-4" />
                              ) : unlocked ? (
                                idx + 1
                              ) : (
                                <Lock className="w-4 h-4" />
                              )}
                            </div>
                            <div className="min-w-0">
                              <p className="text-sm font-extrabold text-ink truncate">{lec.title}</p>
                              <p className="text-[11px] text-muted tabular-nums">
                                {formatDuration(lec.durationSeconds)}
                                {lec.attachments?.length ? ` • ${lec.attachments.length} PDF` : ""}
                              </p>
                            </div>
                          </div>
                          {lec.isFreePreview && !enrolled && <Badge tone="success">Free</Badge>}
                        </button>
                      );
                    })}
                  </div>
                </Card>
              </>
            )}
          </div>
        </div>
      )}

      {/* LIVE CLASSES TAB */}
      {tab === "live" && (
        <div className="space-y-4">
          {liveSessions.length === 0 ? (
            <EmptyState
              icon={<Radio className="w-6 h-6" />}
              title="No live classes scheduled"
              description="Check back soon or watch recorded lectures inside the Subjects tab."
            />
          ) : (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
              <div className="lg:col-span-8">
                {activeLive && (
                  <Card padded={false} className="overflow-hidden">
                    {enrolled && activeLiveYtId ? (
                      <div className="relative aspect-video w-full bg-black">
                        <iframe
                          src={youtubeEmbedUrl(activeLiveYtId)}
                          title={activeLive.title}
                          className="w-full h-full"
                          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                          allowFullScreen
                        />
                      </div>
                    ) : (
                      <div className="aspect-video w-full bg-well flex flex-col items-center justify-center p-6 text-center gap-3">
                        {enrolled ? (
                          <Radio className="w-10 h-10 text-muted" />
                        ) : (
                          <Lock className="w-10 h-10 text-warning" />
                        )}
                        <p className="text-base font-extrabold text-ink">
                          {enrolled
                            ? "Live stream link will open when session starts"
                            : "Enroll in this batch to join Live Classes"}
                        </p>
                      </div>
                    )}
                    <div className="p-5 space-y-1.5">
                      <Badge
                        tone={
                          activeLive.status === "LIVE"
                            ? "danger"
                            : activeLive.status === "UPCOMING"
                            ? "warning"
                            : "neutral"
                        }
                      >
                        {activeLive.status}
                      </Badge>
                      <h2 className="text-xl font-extrabold text-ink">{activeLive.title}</h2>
                      <p className="text-xs text-muted">
                        {activeLive.subjectName} • {activeLive.teacherName} •{" "}
                        {formatIstDateTime(activeLive.scheduledStartMillis)}
                      </p>
                    </div>
                  </Card>
                )}
              </div>

              <Card className="lg:col-span-4 space-y-2">
                <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
                  Schedule ({liveSessions.length})
                </p>
                {liveSessions.map((s) => (
                  <button
                    key={s.id}
                    onClick={() => setActiveLive(s)}
                    className={`w-full p-3 rounded-input border text-left transition ${
                      activeLive?.id === s.id
                        ? "border-brand bg-brand-soft/60"
                        : "border-border bg-canvas hover:bg-well"
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <Badge
                        tone={
                          s.status === "LIVE"
                            ? "danger"
                            : s.status === "UPCOMING"
                            ? "warning"
                            : "neutral"
                        }
                      >
                        {s.status}
                      </Badge>
                      <span className="text-[11px] text-muted">
                        {formatIstDateTime(s.scheduledStartMillis)}
                      </span>
                    </div>
                    <p className="text-sm font-extrabold text-ink mt-1.5 truncate">{s.title}</p>
                    <p className="text-xs text-muted truncate">
                      {s.subjectName} • {s.teacherName}
                    </p>
                  </button>
                ))}
              </Card>
            </div>
          )}
        </div>
      )}

      {/* TESTS TAB */}
      {tab === "tests" && (
        <div className="space-y-4">
          {!user ? (
            <EmptyState
              icon={<ClipboardList className="w-6 h-6" />}
              title="Sign in to attempt MCQ tests"
              description="Track your scores, negative marking accuracy, and attempt history across phone and web."
              action={
                <Button
                  variant="dark"
                  onClick={() => openAuthModal("Sign in with Google to open MCQ tests.")}
                >
                  Sign in with Google
                </Button>
              }
            />
          ) : tests.length === 0 ? (
            <EmptyState
              icon={<ClipboardList className="w-6 h-6" />}
              title="No tests published yet"
              description="Chapter mock tests and bilingual quizzes will appear here once added."
            />
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {tests.map((test) => {
                const best = bestScoreForTest(test.id);
                const unlocked = enrolled || !!test.isFree;
                return (
                  <Card key={test.id} className="flex flex-col gap-3">
                    <div className="flex items-center justify-between gap-2">
                      <Badge tone={test.isFree ? "success" : "brand"}>
                        {test.isFree ? "Free Mock" : "Batch Test"}
                      </Badge>
                      {best && (
                        <Badge tone="warning">
                          <Trophy className="w-3 h-3" /> Best {best.percentScore}%
                        </Badge>
                      )}
                    </div>
                    <div>
                      <h3 className="text-base font-extrabold text-ink">{test.title}</h3>
                      <p className="text-xs text-muted mt-0.5">{test.subjectName || "Mixed"}</p>
                    </div>
                    <div className="text-xs font-bold text-slate space-y-1 tabular-nums">
                      <p>
                        {test.totalQuestions} Qs • {test.durationMinutes} min • Max{" "}
                        {formatMarks(test.totalQuestions * test.marksPerQuestion)} marks
                      </p>
                      <p className="text-muted">
                        Marking: +{formatMarks(test.marksPerQuestion)} /{" "}
                        {test.negativeMarks > 0
                          ? `-${formatMarks(test.negativeMarks)}`
                          : "No negative"}
                      </p>
                    </div>
                    <div className="mt-auto pt-2">
                      {unlocked ? (
                        <Link href={`/classroom/${batchId}/tests/${test.id}`}>
                          <Button variant="primary" className="w-full">
                            {best ? "Re-attempt Test" : "Start Exam →"}
                          </Button>
                        </Link>
                      ) : (
                        <Button
                          variant="secondary"
                          className="w-full"
                          onClick={() => router.push(`/checkout/COURSE/${batchId}`)}
                        >
                          <Lock className="w-4 h-4" /> Enroll to Unlock
                        </Button>
                      )}
                    </div>
                  </Card>
                );
              })}
            </div>
          )}
        </div>
      )}
    </div>
  );
}

export default function BatchClassroomPage() {
  return (
    <Suspense fallback={<Card className="py-16 text-center text-sm text-muted">Loading classroom…</Card>}>
      <BatchClassroomContent />
    </Suspense>
  );
}
