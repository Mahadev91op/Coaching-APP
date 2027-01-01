"use client";

import React from "react";
import { ShieldCheck, Target, Check, GraduationCap, Terminal } from "lucide-react";
import { useApp } from "@/lib/store";
import { VALID_CATEGORIES, type CategoryOption } from "@/lib/types";
import { missingEnvKeys, FIRESTORE_DATABASE_ID } from "@/lib/firebase";
import { normalizeCategory } from "@/lib/utils";
import { Badge, Button, Modal } from "./ui";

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
    closeAuthModal,
    signInWithGoogle,
    isConfigured,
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
          <div className="w-14 h-14 rounded-2xl bg-brand-soft text-brand flex items-center justify-center">
            <GraduationCap className="w-7 h-7" />
          </div>
          <Badge tone="brand">Instant Cross-Device Sync</Badge>
          <p className="text-sm text-slate max-w-xs">
            {authModalReason ||
              "Access enrolled classes, attempt timed MCQ tests, track daily streak, and save bookmarks."}
          </p>
        </div>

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

  const popularExams = (goalCatalog?.popularExams || []).filter((g) => g.isEnabled);

  return (
    <Modal
      open={goalModalOpen}
      onClose={() => setGoalModalOpen(false)}
      title="Select Your Exam Goal"
      subtitle="Personalize batches, notes, and live class recommendations"
      maxWidth="max-w-lg"
    >
      <div className="space-y-5">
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
                  onClick={() => {
                    void setGoal(cat, null);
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
                    onClick={() => {
                      void setGoal(normalizeCategory(g.categoryGroup || g.title), g.title);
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
      </div>
    </Modal>
  );
};
