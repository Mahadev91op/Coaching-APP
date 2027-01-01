"use client";

import React, { useMemo, useState } from "react";
import { ShieldCheck, Target, Check, Terminal, AlertTriangle, Copy, Search, Sparkles } from "lucide-react";
import { useApp } from "@/lib/store";
import { VALID_CATEGORIES, type CategoryOption } from "@/lib/types";
import { missingEnvKeys, FIRESTORE_DATABASE_ID } from "@/lib/firebase";
import { normalizeCategory } from "@/lib/utils";
import { Badge, Button, Input, Modal } from "./ui";

const CATEGORY_INFO: Record<CategoryOption, string> = {
  All: "Browse every batch, test series & note",
  "Class 11": "Board foundation & NCERT syllabus",
  "Class 12": "Boards, crash courses & PYQ packs",
  "JEE/NEET": "Target batches, DPPs & mock exams",
  College: "UG semesters, BA/BSc/BCom notes",
};

export const AuthModal: React.FC = () => {
  const {
    authModalOpen,
    authModalReason,
    authModalError,
    closeAuthModal,
    signInWithGoogle,
    isConfigured,
    toast,
  } = useApp();

  return (
    <Modal
      open={authModalOpen}
      onClose={closeAuthModal}
      title="Sign in to DevSam Academy"
      subtitle="One Google account syncs your Android app & Website"
      maxWidth="max-w-md"
    >
      <div className="space-y-5">
        <div className="flex flex-col items-center text-center space-y-2 py-2">
          <img
            src="/images/devsam-logo.png"
            alt="DevSam Academy"
            className="w-16 h-16 rounded-2xl object-cover border border-border-strong shadow-sm"
          />
          <Badge tone="brand">Instant Cross-Device Sync</Badge>
          <p className="text-sm text-slate max-w-xs">
            {authModalReason ||
              "Access enrolled classes, attempt timed MCQ tests, track daily streak, and save bookmarks."}
          </p>
        </div>

        {authModalError?.code === "auth/unauthorized-domain" ? (
          <div className="rounded-input border border-warning/40 bg-warning-soft p-3.5 space-y-2.5 text-left">
            <div className="flex items-center gap-2 text-xs font-extrabold text-warning">
              <AlertTriangle className="w-4 h-4 shrink-0" />
              Domain not enabled for Sign-In
            </div>
            <p className="text-xs text-slate leading-relaxed">
              Google Sign-In is temporarily unavailable on this web address. Open{" "}
              <a
                href="https://gurukul-web-wheat.vercel.app"
                className="font-bold text-brand hover:underline"
              >
                gurukul-web-wheat.vercel.app
              </a>{" "}
              or share the domain below with the admin to enable it.
            </p>
            {authModalError.hostname && (
              <div className="flex items-center justify-between gap-2 rounded-lg border border-border-strong bg-card px-2.5 py-1.5">
                <code className="text-xs font-mono font-bold text-ink truncate">
                  {authModalError.hostname}
                </code>
                <button
                  type="button"
                  onClick={() => {
                    navigator.clipboard?.writeText(authModalError.hostname || "");
                    toast(`Copied ${authModalError.hostname}`);
                  }}
                  className="inline-flex items-center gap-1 text-xs font-bold text-brand hover:underline shrink-0"
                >
                  <Copy className="w-3.5 h-3.5" /> Copy
                </button>
              </div>
            )}
          </div>
        ) : (
          authModalError && (
            <div className="rounded-input border border-danger/30 bg-danger-soft px-3.5 py-2.5 text-xs font-bold text-danger">
              {authModalError.message}
            </div>
          )
        )}

        {!isConfigured ? (
          <div className="rounded-input border border-warning/30 bg-warning-soft p-3.5 text-xs text-warning space-y-1.5">
            <div className="flex items-center gap-1.5 font-extrabold">
              <Terminal className="w-4 h-4" /> Firebase config missing
            </div>
            <p>
              Copy <code className="font-mono">.env.example</code> to{" "}
              <code className="font-mono">.env.local</code> and add:{" "}
              {missingEnvKeys.join(", ")} (DB:{" "}
              <code className="font-mono">{FIRESTORE_DATABASE_ID.slice(0, 22)}…</code>).
            </p>
          </div>
        ) : (
          <Button
            variant="dark"
            size="lg"
            className="w-full"
            onClick={() => void signInWithGoogle()}
          >
            <svg className="w-4 h-4" viewBox="0 0 24 24">
              <path
                fill="currentColor"
                d="M21.35 11.1h-9.18v2.73h6.51c-.33 3.81-3.5 5.44-6.5 5.44C8.36 19.27 5 16.25 5 12c0-4.1 3.2-7.27 7.2-7.27 3.09 0 4.9 1.97 4.9 1.97L19 4.72S16.56 2 12.1 2C6.42 2 2.03 6.8 2.03 12c0 5.05 4.13 10 10.22 10 5.35 0 9.25-3.67 9.25-9.09 0-1.15-.15-1.81-.15-1.81Z"
              />
            </svg>
            Continue with Google
          </Button>
        )}

        <div className="flex items-center justify-center gap-1.5 text-[11px] text-muted">
          <ShieldCheck className="w-3.5 h-3.5 text-success" />
          Protected by Firebase Auth & owner-isolated Firestore rules
        </div>
      </div>
    </Modal>
  );
};

export const GoalPickerModal: React.FC = () => {
  const {
    goalModalOpen,
    setGoalModalOpen,
    selectedCategory,
    selectedGoalLabel,
    goalCatalog,
    setGoal,
  } = useApp();

  const [queryText, setQueryText] = useState("");
  const q = queryText.trim().toLowerCase();

  const matchGoal = (title?: string, shortLabel?: string, subtitle?: string) => {
    if (!q) return true;
    return `${title || ""} ${shortLabel || ""} ${subtitle || ""}`.toLowerCase().includes(q);
  };

  const popularExams = useMemo(
    () =>
      (goalCatalog?.popularExams || []).filter(
        (g) => g.isEnabled !== false && matchGoal(g.title, g.shortLabel, g.subtitle)
      ),
    [goalCatalog, q]
  );

  const allExams = useMemo(
    () =>
      (goalCatalog?.allExams || []).filter(
        (g) => g.isEnabled !== false && matchGoal(g.title, g.shortLabel, g.subtitle)
      ),
    [goalCatalog, q]
  );

  const otherOfferings = useMemo(
    () =>
      (goalCatalog?.otherOfferings || []).filter(
        (g) => g.isEnabled !== false && matchGoal(g.title, g.shortLabel, g.subtitle)
      ),
    [goalCatalog, q]
  );

  const hasAnyCatalog =
    (goalCatalog?.popularExams?.length || 0) +
      (goalCatalog?.allExams?.length || 0) +
      (goalCatalog?.otherOfferings?.length || 0) >
    0;

  return (
    <Modal
      open={goalModalOpen}
      onClose={() => {
        setQueryText("");
        setGoalModalOpen(false);
      }}
      title="Select Your Exam Goal"
      subtitle="Personalize batches, notes, and live class recommendations"
      maxWidth="max-w-lg"
    >
      <div className="space-y-5">
        {hasAnyCatalog && (
          <div className="relative">
            <Search className="w-4 h-4 text-muted absolute left-3.5 top-1/2 -translate-y-1/2" />
            <Input
              value={queryText}
              onChange={(e) => setQueryText(e.target.value)}
              placeholder="Search exams (NEET, JEE, Class 12, SSC...)"
              className="pl-10"
            />
          </div>
        )}

        <div className="space-y-2">
          <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
            Quick Categories
          </p>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            {VALID_CATEGORIES.map((cat) => {
              const active = selectedCategory === cat && !selectedGoalLabel;
              return (
                <button
                  key={cat}
                  type="button"
                  onClick={() => {
                    void setGoal(cat, null);
                    setQueryText("");
                    setGoalModalOpen(false);
                  }}
                  className={`press-scale flex items-start justify-between gap-2 p-3.5 rounded-input border text-left ${
                    active
                      ? "bg-brand-soft border-brand text-brand"
                      : "bg-canvas border-border-strong hover:bg-well text-ink"
                  }`}
                >
                  <div>
                    <p className="text-sm font-extrabold">{cat}</p>
                    <p className="text-[11px] text-muted mt-0.5">{CATEGORY_INFO[cat]}</p>
                  </div>
                  {active && <Check className="w-4 h-4 shrink-0 mt-0.5" />}
                </button>
              );
            })}
          </div>
        </div>

        {popularExams.length > 0 && (
          <div className="space-y-2">
            <p className="text-xs font-extrabold uppercase tracking-wider text-muted flex items-center gap-1.5">
              <Target className="w-3.5 h-3.5 text-brand" /> Popular Exams
            </p>
            <div className="flex flex-wrap gap-2">
              {popularExams.map((g) => {
                const active = selectedGoalLabel === g.title;
                return (
                  <button
                    key={g.id}
                    type="button"
                    onClick={() => {
                      void setGoal(normalizeCategory(g.categoryGroup || g.title), g.title);
                      setQueryText("");
                      setGoalModalOpen(false);
                    }}
                    className={`press-scale h-9 px-3.5 rounded-full text-xs font-bold border ${
                      active
                        ? "bg-ink text-card border-ink"
                        : "bg-card text-slate border-border-strong hover:bg-well"
                    }`}
                  >
                    {g.shortLabel || g.title}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {allExams.length > 0 && (
          <div className="space-y-2">
            <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
              All Exams ({allExams.length})
            </p>
            <div className="flex flex-wrap gap-2">
              {allExams.map((g) => {
                const active = selectedGoalLabel === g.title;
                return (
                  <button
                    key={g.id}
                    type="button"
                    onClick={() => {
                      void setGoal(normalizeCategory(g.categoryGroup || g.title), g.title);
                      setQueryText("");
                      setGoalModalOpen(false);
                    }}
                    className={`press-scale h-9 px-3 rounded-full text-xs font-bold border ${
                      active
                        ? "bg-brand text-white border-brand"
                        : "bg-canvas text-slate border-border hover:bg-well"
                    }`}
                  >
                    {g.shortLabel || g.title}
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {otherOfferings.length > 0 && (
          <div className="space-y-2">
            <p className="text-xs font-extrabold uppercase tracking-wider text-muted flex items-center gap-1.5">
              <Sparkles className="w-3.5 h-3.5 text-teal" /> Other Offerings
            </p>
            <div className="flex flex-wrap gap-2">
              {otherOfferings.map((g) => {
                const active = selectedGoalLabel === g.title;
                return (
                  <button
                    key={g.id}
                    type="button"
                    onClick={() => {
                      void setGoal(normalizeCategory(g.categoryGroup || g.title), g.title);
                      setQueryText("");
                      setGoalModalOpen(false);
                    }}
                    className={`press-scale h-9 px-3 rounded-full text-xs font-bold border ${
                      active
                        ? "bg-pastel-teal-bg text-pastel-teal-fg border-teal/40"
                        : "bg-canvas text-slate border-border hover:bg-well"
                    }`}
                  >
                    {g.shortLabel || g.title}
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </div>
    </Modal>
  );
};
