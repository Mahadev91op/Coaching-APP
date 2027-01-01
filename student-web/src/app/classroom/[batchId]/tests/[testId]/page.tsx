"use client";

import React, { useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { useParams } from "next/navigation";
import {
  ArrowLeft,
  CheckCircle2,
  Clock,
  Flag,
  LayoutGrid,
  Languages,
  RotateCcw,
  Trophy,
  XCircle,
} from "lucide-react";
import {
  addDoc,
  collection,
  doc,
  getDoc,
  getDocs,
  serverTimestamp,
} from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type { McqQuestion, TestLanguageMode, TestPaper } from "@/lib/types";
import { formatDuration, formatExamTimer, formatMarks } from "@/lib/utils";
import { Badge, Button, Card, EmptyState, Modal } from "@/components/ui";

interface ResultSummary {
  totalQuestions: number;
  answeredCount: number;
  correctCount: number;
  wrongCount: number;
  skippedCount: number;
  scoreMarks: number;
  maxMarks: number;
  percentScore: number;
  timeTakenSeconds: number;
  savedToCloud: boolean;
}

export default function McqTestEnginePage() {
  const params = useParams<{ batchId: string; testId: string }>();
  const { user, openAuthModal, toast } = useApp();

  const batchId = params?.batchId || "";
  const testId = params?.testId || "";

  const [paper, setPaper] = useState<TestPaper | null>(null);
  const [questions, setQuestions] = useState<McqQuestion[]>([]);
  const [loading, setLoading] = useState(true);

  const [langMode, setLangMode] = useState<TestLanguageMode>("BILINGUAL");
  const [currentIdx, setCurrentIdx] = useState(0);
  const [answers, setAnswers] = useState<number[]>([]);
  const [flagged, setFlagged] = useState<boolean[]>([]);
  const [secondsLeft, setSecondsLeft] = useState(900);
  const [submitted, setSubmitted] = useState<ResultSummary | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [confirmSubmitOpen, setConfirmSubmitOpen] = useState(false);
  const [mobilePaletteOpen, setMobilePaletteOpen] = useState(false);

  const startEpochRef = useRef<number>(Date.now());
  const autoSubmittedRef = useRef(false);
  const handleSubmitRef = useRef<() => Promise<void>>(async () => {});

  useEffect(() => {
    const db = getClientDb();
    if (!db || !user || !batchId || !testId) {
      setLoading(false);
      return;
    }

    const load = async () => {
      setLoading(true);
      try {
        const [pSnap, qSnap] = await Promise.all([
          getDoc(doc(db, "batches", batchId, "tests", testId)),
          getDocs(collection(db, "batches", batchId, "tests", testId, "questions")),
        ]);
        if (pSnap.exists()) {
          const p = { id: pSnap.id, ...(pSnap.data() as Omit<TestPaper, "id">) };
          setPaper(p);
          setSecondsLeft(Math.max(60, (p.durationMinutes || 15) * 60));
        }
        const qRows = qSnap.docs
          .map((d) => ({ id: d.id, ...(d.data() as Omit<McqQuestion, "id">) }))
          .sort((a, b) => (a.orderIndex || 0) - (b.orderIndex || 0));
        setQuestions(qRows);
        setAnswers(new Array(qRows.length).fill(-1));
        setFlagged(new Array(qRows.length).fill(false));
        startEpochRef.current = Date.now();
        autoSubmittedRef.current = false;
      } catch (err) {
        toast(err instanceof Error ? err.message : "Failed to load test", "error");
      } finally {
        setLoading(false);
      }
    };

    void load();
  }, [batchId, testId, user, toast]);

  const handleSubmit = async () => {
    if (!paper || questions.length === 0 || submitting || submitted) return;
    setSubmitting(true);

    const marksPerQ = Number(paper.marksPerQuestion) || 1;
    const negPerQ = Number(paper.negativeMarks) || 0;
    let answered = 0;
    let correct = 0;
    let wrong = 0;

    questions.forEach((q, idx) => {
      const pick = answers[idx] ?? -1;
      if (pick >= 0) {
        answered++;
        if (pick === q.correctIndex) correct++;
        else wrong++;
      }
    });

    const skipped = questions.length - answered;
    const rawScore = correct * marksPerQ - wrong * negPerQ;
    const maxMarks = questions.length * marksPerQ;
    const percentScore =
      maxMarks > 0 ? Math.max(0, Math.min(100, Math.round((rawScore / maxMarks) * 100))) : 0;
    const timeTakenSeconds = Math.max(
      1,
      Math.min(28800, Math.round((Date.now() - startEpochRef.current) / 1000))
    );

    let savedToCloud = false;
    const db = getClientDb();
    if (user && db) {
      try {
        await addDoc(collection(db, "users", user.uid, "test_attempts"), {
          testId,
          batchId,
          testTitle: (paper.title || "MCQ Test").slice(0, 160),
          totalQuestions: questions.length,
          answeredCount: answered,
          correctCount: correct,
          wrongCount: wrong,
          skippedCount: skipped,
          scoreMarks: Number(rawScore.toFixed(2)),
          maxMarks: Number(maxMarks.toFixed(2)),
          percentScore,
          timeTakenSeconds,
          selectedAnswers: answers.map((a) => (Number.isInteger(a) ? a : -1)),
          createdAt: serverTimestamp(),
        });
        savedToCloud = true;
        toast("Test submitted & score saved!");
      } catch (err) {
        toast(err instanceof Error ? err.message : "Could not save attempt", "error");
      }
    }

    setSubmitted({
      totalQuestions: questions.length,
      answeredCount: answered,
      correctCount: correct,
      wrongCount: wrong,
      skippedCount: skipped,
      scoreMarks: Number(rawScore.toFixed(2)),
      maxMarks: Number(maxMarks.toFixed(2)),
      percentScore,
      timeTakenSeconds,
      savedToCloud,
    });
    setSubmitting(false);
  };

  // Always keep latest submit handler ref so timer auto-submit never sends stale empty answers
  useEffect(() => {
    handleSubmitRef.current = handleSubmit;
  });

  // Wall-clock countdown timer
  useEffect(() => {
    if (loading || submitted || questions.length === 0) return;
    const timer = window.setInterval(() => {
      setSecondsLeft((prev) => {
        if (prev <= 1) {
          if (!autoSubmittedRef.current) {
            autoSubmittedRef.current = true;
            void handleSubmitRef.current();
          }
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(timer);
  }, [loading, submitted, questions.length]);

  const counts = useMemo(() => {
    const answered = answers.filter((a) => a >= 0).length;
    const marked = flagged.filter(Boolean).length;
    return { answered, marked, left: Math.max(0, questions.length - answered) };
  }, [answers, flagged, questions.length]);

  if (!user) {
    return (
      <div className="max-w-lg mx-auto pt-20 px-4">
        <EmptyState
          icon={<Trophy className="w-6 h-6" />}
          title="Sign in to start exam"
          description="Sign in with your Google account so your test score and attempt history sync with your Android app."
          action={
            <Button variant="dark" onClick={() => openAuthModal()}>
              Sign in with Google
            </Button>
          }
        />
      </div>
    );
  }

  if (loading) {
    return <div className="py-24 text-center text-sm text-muted">Loading exam questions…</div>;
  }

  if (!paper || questions.length === 0) {
    return (
      <div className="max-w-lg mx-auto pt-20 px-4">
        <EmptyState
          icon={<Clock className="w-6 h-6" />}
          title="No questions available"
          description="This test paper does not have questions published yet."
          action={
            <Link href={`/classroom/${batchId}?tab=tests`}>
              <Button variant="primary">Back to Classroom</Button>
            </Link>
          }
        />
      </div>
    );
  }

  // RESULT & SOLUTIONS VIEW
  if (submitted) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-8 space-y-6 animate-fade-up">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <Link
            href={`/classroom/${batchId}?tab=tests`}
            className="inline-flex items-center gap-1.5 text-sm font-bold text-slate hover:text-ink"
          >
            <ArrowLeft className="w-4 h-4" /> Back to Tests
          </Link>
          <Badge tone={submitted.savedToCloud ? "success" : "warning"}>
            {submitted.savedToCloud ? "Synced to Firestore" : "Local Result"}
          </Badge>
        </div>

        <Card className="text-center space-y-4 astryx-hero-grid py-8">
          <div className="w-16 h-16 rounded-2xl bg-warning-soft text-warning flex items-center justify-center mx-auto">
            <Trophy className="w-8 h-8" />
          </div>
          <div>
            <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
              {paper.title}
            </p>
            <h1 className="text-4xl font-extrabold text-ink mt-1 tabular-nums">
              {formatMarks(submitted.scoreMarks)} / {formatMarks(submitted.maxMarks)}
            </h1>
            <p className="text-sm font-bold text-brand mt-1 tabular-nums">
              {submitted.percentScore}% Score • Completed in{" "}
              {formatDuration(submitted.timeTakenSeconds)}
            </p>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 max-w-2xl mx-auto pt-3 tabular-nums">
            <div className="rounded-input bg-card border border-border p-3">
              <p className="text-[11px] font-bold text-muted uppercase">Correct</p>
              <p className="text-xl font-extrabold text-success">{submitted.correctCount}</p>
            </div>
            <div className="rounded-input bg-card border border-border p-3">
              <p className="text-[11px] font-bold text-muted uppercase">Wrong</p>
              <p className="text-xl font-extrabold text-danger">{submitted.wrongCount}</p>
            </div>
            <div className="rounded-input bg-card border border-border p-3">
              <p className="text-[11px] font-bold text-muted uppercase">Skipped</p>
              <p className="text-xl font-extrabold text-slate">{submitted.skippedCount}</p>
            </div>
            <div className="rounded-input bg-card border border-border p-3">
              <p className="text-[11px] font-bold text-muted uppercase">Accuracy</p>
              <p className="text-xl font-extrabold text-ink">
                {submitted.answeredCount > 0
                  ? Math.round((submitted.correctCount / submitted.answeredCount) * 100)
                  : 0}
                %
              </p>
            </div>
          </div>

          <div className="pt-2">
            <Button
              variant="secondary"
              onClick={() => {
                setSubmitted(null);
                setAnswers(new Array(questions.length).fill(-1));
                setFlagged(new Array(questions.length).fill(false));
                setCurrentIdx(0);
                setSecondsLeft(Math.max(60, (paper.durationMinutes || 15) * 60));
                startEpochRef.current = Date.now();
                autoSubmittedRef.current = false;
              }}
            >
              <RotateCcw className="w-4 h-4" /> Re-attempt Test
            </Button>
          </div>
        </Card>

        {/* Detailed Solutions */}
        <div className="space-y-3">
          <h2 className="text-lg font-extrabold text-ink">Answer Key & Explanations</h2>
          {questions.map((q, idx) => {
            const pick = answers[idx];
            const isCorrect = pick === q.correctIndex;
            const opts = langMode === "ENGLISH" ? q.optionsEn : q.optionsHi.length ? q.optionsHi : q.optionsEn;
            return (
              <Card key={q.id} className="space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <span className="text-xs font-extrabold text-muted">Question {idx + 1}</span>
                  {pick < 0 ? (
                    <Badge tone="neutral">Skipped</Badge>
                  ) : isCorrect ? (
                    <Badge tone="success">
                      <CheckCircle2 className="w-3 h-3" /> Correct
                    </Badge>
                  ) : (
                    <Badge tone="danger">
                      <XCircle className="w-3 h-3" /> Wrong
                    </Badge>
                  )}
                </div>
                {langMode !== "ENGLISH" && q.questionHi && (
                  <p className="text-sm font-bold text-ink">{q.questionHi}</p>
                )}
                {langMode !== "HINDI" && q.questionEn && (
                  <p className="text-sm font-semibold text-slate">{q.questionEn}</p>
                )}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-xs">
                  {opts.map((opt, oIdx) => {
                    const correctOpt = oIdx === q.correctIndex;
                    const pickedWrong = oIdx === pick && !isCorrect;
                    return (
                      <div
                        key={oIdx}
                        className={`p-2.5 rounded-lg border font-bold ${
                          correctOpt
                            ? "border-success bg-success-soft text-success"
                            : pickedWrong
                            ? "border-danger bg-danger-soft text-danger"
                            : "border-border bg-canvas text-slate"
                        }`}
                      >
                        {String.fromCharCode(65 + oIdx)}. {opt}
                      </div>
                    );
                  })}
                </div>
                {(q.explanationHi || q.explanationEn) && (
                  <div className="p-3 rounded-lg bg-well border border-border text-xs text-slate space-y-1">
                    <p className="font-extrabold text-ink uppercase tracking-wide">Explanation</p>
                    {q.explanationHi && <p>{q.explanationHi}</p>}
                    {q.explanationEn && <p className="text-muted">{q.explanationEn}</p>}
                  </div>
                )}
              </Card>
            );
          })}
        </div>
      </div>
    );
  }

  // LIVE EXAM ENGINE
  const q = questions[currentIdx];
  const optCount = Math.max(q.optionsEn.length, q.optionsHi.length);
  const lowTime = secondsLeft < 120;

  return (
    <div className="min-h-screen flex flex-col bg-canvas">
      {/* Top Exam Bar */}
      <header className="sticky top-0 z-30 h-16 bg-card border-b border-border px-4 sm:px-6 flex items-center justify-between gap-3">
        <div className="min-w-0 flex items-center gap-3">
          <Link
            href={`/classroom/${batchId}?tab=tests`}
            className="w-9 h-9 rounded-lg border border-border-strong flex items-center justify-center text-ink hover:bg-well shrink-0"
            aria-label="Exit exam"
          >
            <ArrowLeft className="w-4 h-4" />
          </Link>
          <div className="min-w-0">
            <p className="text-sm font-extrabold text-ink truncate">{paper.title}</p>
            <p className="text-[11px] text-muted tabular-nums">
              Q {currentIdx + 1} / {questions.length} • +{formatMarks(paper.marksPerQuestion)} /{" "}
              {paper.negativeMarks > 0 ? `-${formatMarks(paper.negativeMarks)}` : "0"}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={() => setMobilePaletteOpen(true)}
            aria-label="Open question palette"
            className="lg:hidden h-9 px-2.5 rounded-lg border border-border-strong bg-card text-xs font-extrabold text-ink inline-flex items-center gap-1"
          >
            <LayoutGrid className="w-3.5 h-3.5 text-brand" />
            <span className="tabular-nums">{counts.answered}/{questions.length}</span>
          </button>

          <button
            type="button"
            onClick={() =>
              setLangMode((prev) =>
                prev === "BILINGUAL" ? "HINDI" : prev === "HINDI" ? "ENGLISH" : "BILINGUAL"
              )
            }
            className="h-9 px-2.5 sm:px-3 rounded-lg border border-border-strong bg-well text-xs font-extrabold text-ink inline-flex items-center gap-1.5"
          >
            <Languages className="w-3.5 h-3.5 text-brand" />
            <span className="hidden sm:inline">
              {langMode === "BILINGUAL" ? "HI + EN" : langMode === "HINDI" ? "हिंदी" : "English"}
            </span>
          </button>

          <div
            className={`h-9 px-2.5 sm:px-3 rounded-lg border font-mono text-xs sm:text-sm font-extrabold inline-flex items-center gap-1.5 tabular-nums ${
              lowTime
                ? "bg-danger-soft text-danger border-danger/30 animate-pulse"
                : "bg-card text-ink border-border-strong"
            }`}
          >
            <Clock className="w-4 h-4" />
            {formatExamTimer(secondsLeft)}
          </div>
        </div>
      </header>

      {/* Main Split: Question + Palette */}
      <div className="max-w-6xl w-full mx-auto flex-1 grid grid-cols-1 lg:grid-cols-12 gap-5 p-4 sm:p-6 items-start">
        <Card className="lg:col-span-8 space-y-5">
          <div className="flex items-center justify-between gap-2">
            <Badge tone="brand">Question {currentIdx + 1}</Badge>
            <button
              onClick={() =>
                setFlagged((prev) => prev.map((f, i) => (i === currentIdx ? !f : f)))
              }
              className={`h-8 px-3 rounded-full text-xs font-extrabold inline-flex items-center gap-1 border transition ${
                flagged[currentIdx]
                  ? "bg-warning-soft text-warning border-warning/40"
                  : "bg-canvas text-slate border-border-strong hover:bg-well"
              }`}
            >
              <Flag className="w-3.5 h-3.5" />
              {flagged[currentIdx] ? "Marked for Review" : "Mark for Review"}
            </button>
          </div>

          <div className="space-y-2">
            {langMode !== "ENGLISH" && q.questionHi && (
              <p className="text-lg font-extrabold text-ink leading-relaxed">{q.questionHi}</p>
            )}
            {langMode !== "HINDI" && q.questionEn && (
              <p className="text-base font-semibold text-slate leading-relaxed">{q.questionEn}</p>
            )}
          </div>

          <div className="space-y-2.5">
            {Array.from({ length: optCount }).map((_, oIdx) => {
              const selected = answers[currentIdx] === oIdx;
              const hi = q.optionsHi[oIdx] || "";
              const en = q.optionsEn[oIdx] || "";
              return (
                <button
                  key={oIdx}
                  onClick={() =>
                    setAnswers((prev) =>
                      prev.map((a, i) => (i === currentIdx ? (a === oIdx ? -1 : oIdx) : a))
                    )
                  }
                  className={`press-scale w-full p-4 rounded-input border text-left flex items-start gap-3 transition ${
                    selected
                      ? "bg-brand-soft border-brand text-ink"
                      : "bg-canvas border-border-strong hover:bg-well text-ink"
                  }`}
                >
                  <span
                    className={`w-7 h-7 rounded-full flex items-center justify-center text-xs font-extrabold shrink-0 ${
                      selected ? "bg-brand text-white" : "bg-card border border-border-strong"
                    }`}
                  >
                    {String.fromCharCode(65 + oIdx)}
                  </span>
                  <div className="min-w-0 space-y-0.5">
                    {langMode !== "ENGLISH" && hi && (
                      <p className="text-sm font-bold text-ink">{hi}</p>
                    )}
                    {langMode !== "HINDI" && en && (
                      <p className="text-xs font-semibold text-slate">{en}</p>
                    )}
                  </div>
                </button>
              );
            })}
          </div>

          <div className="flex items-center justify-between gap-2 pt-3 border-t border-border">
            <Button
              variant="secondary"
              disabled={currentIdx === 0}
              onClick={() => setCurrentIdx((i) => Math.max(0, i - 1))}
            >
              Previous
            </Button>
            {currentIdx < questions.length - 1 ? (
              <Button variant="dark" onClick={() => setCurrentIdx((i) => i + 1)}>
                Save & Next →
              </Button>
            ) : (
              <Button variant="success" loading={submitting} onClick={() => setConfirmSubmitOpen(true)}>
                Submit Exam
              </Button>
            )}
          </div>
        </Card>

        {/* Right: Question Palette */}
        <Card className="lg:col-span-4 space-y-4">
          <div className="flex items-center justify-between">
            <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
              Question Palette
            </p>
            <span className="text-xs font-bold text-ink tabular-nums">
              {counts.answered}/{questions.length}
            </span>
          </div>

          <div className="grid grid-cols-5 gap-2">
            {questions.map((_, i) => {
              const isCur = i === currentIdx;
              const isAns = answers[i] >= 0;
              const isFlag = flagged[i];
              return (
                <button
                  key={i}
                  onClick={() => setCurrentIdx(i)}
                  className={`h-10 rounded-lg text-xs font-extrabold border tabular-nums transition ${
                    isCur
                      ? "bg-ink text-card border-ink ring-2 ring-brand/40"
                      : isFlag
                      ? "bg-warning-soft text-warning border-warning/40"
                      : isAns
                      ? "bg-success-soft text-success border-success/40"
                      : "bg-canvas text-slate border-border-strong hover:bg-well"
                  }`}
                >
                  {i + 1}
                </button>
              );
            })}
          </div>

          <div className="grid grid-cols-3 gap-2 text-[10px] font-bold text-muted pt-2 border-t border-border">
            <span>Answered: {counts.answered}</span>
            <span>Marked: {counts.marked}</span>
            <span>Left: {counts.left}</span>
          </div>

          <Button
            variant="success"
            className="w-full"
            loading={submitting}
            onClick={() => setConfirmSubmitOpen(true)}
          >
            Submit Final Test
          </Button>
        </Card>
      </div>

      {/* Mobile Question Palette Modal */}
      <Modal
        open={mobilePaletteOpen}
        onClose={() => setMobilePaletteOpen(false)}
        title="Question Palette"
        subtitle={`${counts.answered} answered • ${counts.marked} marked • ${counts.left} left`}
        maxWidth="max-w-sm"
      >
        <div className="space-y-4">
          <div className="grid grid-cols-5 gap-2">
            {questions.map((_, i) => {
              const isCur = i === currentIdx;
              const isAns = answers[i] >= 0;
              const isFlag = flagged[i];
              return (
                <button
                  key={i}
                  type="button"
                  onClick={() => {
                    setCurrentIdx(i);
                    setMobilePaletteOpen(false);
                  }}
                  className={`h-10 rounded-lg text-xs font-extrabold border tabular-nums transition ${
                    isCur
                      ? "bg-ink text-card border-ink ring-2 ring-brand/40"
                      : isFlag
                      ? "bg-warning-soft text-warning border-warning/40"
                      : isAns
                      ? "bg-success-soft text-success border-success/40"
                      : "bg-canvas text-slate border-border-strong hover:bg-well"
                  }`}
                >
                  {i + 1}
                </button>
              );
            })}
          </div>
          <Button
            variant="success"
            className="w-full"
            onClick={() => {
              setMobilePaletteOpen(false);
              setConfirmSubmitOpen(true);
            }}
          >
            Submit Final Test
          </Button>
        </div>
      </Modal>

      {/* Confirm Submit Modal */}
      <Modal
        open={confirmSubmitOpen}
        onClose={() => setConfirmSubmitOpen(false)}
        title="Submit Exam Now?"
        subtitle="Review your progress before finishing this test."
        maxWidth="max-w-sm"
      >
        <div className="space-y-4">
          <div className="grid grid-cols-3 gap-2 text-center tabular-nums">
            <div className="rounded-input border border-border bg-success-soft p-3">
              <p className="text-xl font-extrabold text-success">{counts.answered}</p>
              <p className="text-[11px] font-bold text-slate">Answered</p>
            </div>
            <div className="rounded-input border border-border bg-warning-soft p-3">
              <p className="text-xl font-extrabold text-warning">{counts.marked}</p>
              <p className="text-[11px] font-bold text-slate">Marked</p>
            </div>
            <div className="rounded-input border border-border bg-well p-3">
              <p className="text-xl font-extrabold text-ink">{counts.left}</p>
              <p className="text-[11px] font-bold text-slate">Unanswered</p>
            </div>
          </div>
          <div className="flex gap-2 justify-end">
            <Button variant="secondary" onClick={() => setConfirmSubmitOpen(false)}>
              Keep Solving
            </Button>
            <Button
              variant="success"
              loading={submitting}
              onClick={() => {
                setConfirmSubmitOpen(false);
                void handleSubmit();
              }}
            >
              Confirm Submit
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
