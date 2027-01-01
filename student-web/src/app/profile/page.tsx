"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import {
  Bookmark,
  Copy,
  Flame,
  Gift,
  LogIn,
  LogOut,
  ShoppingBag,
  Target,
  Trophy,
} from "lucide-react";
import { collection, getDocs } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type { TestAttemptRecord } from "@/lib/types";
import { formatDuration, formatInr, formatTimestamp } from "@/lib/utils";
import { Badge, Button, Card, EmptyState, SectionHeader } from "@/components/ui";

export default function ProfilePage() {
  const {
    user,
    profile,
    enrollments,
    bookmarks,
    orders,
    selectedCategory,
    selectedGoalLabel,
    preferredLanguage,
    setPreferredLanguage,
    setGoalModalOpen,
    openAuthModal,
    logout,
    toast,
  } = useApp();

  const [attempts, setAttempts] = useState<TestAttemptRecord[]>([]);

  useEffect(() => {
    const db = getClientDb();
    if (!user || !db) {
      setAttempts([]);
      return;
    }
    getDocs(collection(db, "users", user.uid, "test_attempts")).then((snap) => {
      const rows = snap.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<TestAttemptRecord, "id">),
      }));
      rows.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      setAttempts(rows);
    });
  }, [user]);

  if (!user) {
    return (
      <div className="max-w-lg mx-auto py-16 animate-fade-up">
        <EmptyState
          icon={<LogIn className="w-6 h-6" />}
          title="Sign in to view your profile"
          description="Track your daily streak, referral code, saved bookmarks, test history, and order verification status."
          action={
            <Button variant="dark" onClick={() => openAuthModal()}>
              <LogIn className="w-4 h-4" /> Sign in with Google
            </Button>
          }
        />
      </div>
    );
  }

  const goalLabel = selectedGoalLabel || selectedCategory;

  return (
    <div className="space-y-6 animate-fade-up max-w-5xl mx-auto">
      <SectionHeader
        title="My Profile"
        subtitle="Account settings, streak progress, referral code, bookmarks & order history."
        action={
          <Button variant="secondary" size="sm" onClick={() => void logout()}>
            <LogOut className="w-4 h-4" /> Sign Out
          </Button>
        }
      />

      {/* Profile Header Card */}
      <Card className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          {user.photoURL ? (
            <img
              src={user.photoURL}
              alt={user.displayName || "Student"}
              className="w-16 h-16 rounded-full object-cover border border-border-strong shrink-0"
              referrerPolicy="no-referrer"
            />
          ) : (
            <div className="w-16 h-16 rounded-full bg-brand-soft text-brand font-extrabold text-xl flex items-center justify-center shrink-0">
              {(user.displayName || "S").slice(0, 2).toUpperCase()}
            </div>
          )}
          <div className="min-w-0">
            <h2 className="text-xl font-extrabold text-ink truncate">
              {profile?.displayName || user.displayName || "Student"}
            </h2>
            <p className="text-xs text-muted truncate">{user.email}</p>
            <div className="flex flex-wrap gap-2 mt-2">
              <Badge tone="warning">
                <Flame className="w-3 h-3" /> {profile?.streakDays || 1} Day Streak
              </Badge>
              <Badge tone="brand">{enrollments.length} Enrolled</Badge>
            </div>
          </div>
        </div>

        <div className="flex flex-wrap gap-2">
          <Button variant="secondary" size="sm" onClick={() => setGoalModalOpen(true)}>
            <Target className="w-4 h-4 text-brand" /> Goal: {goalLabel}
          </Button>
          <Button
            variant="secondary"
            size="sm"
            onClick={() => void setPreferredLanguage(preferredLanguage === "hi" ? "en" : "hi")}
          >
            {preferredLanguage === "hi" ? "Language: हिंदी" : "Language: English"}
          </Button>
        </div>
      </Card>

      {/* Referral Card */}
      {profile?.referralCode && (
        <Card className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-brand/30 bg-brand-soft/40">
          <div className="flex items-start gap-3">
            <div className="w-11 h-11 rounded-input bg-brand text-white flex items-center justify-center shrink-0">
              <Gift className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-base font-extrabold text-ink">Share Your Referral Code</h3>
              <p className="text-xs text-slate">
                Friends get checkout discounts when they apply your personal code.
              </p>
            </div>
          </div>
          <button
            onClick={() => {
              navigator.clipboard?.writeText(profile.referralCode);
              toast(`Copied referral code: ${profile.referralCode}`);
            }}
            className="press-scale inline-flex items-center gap-2 h-11 px-4 rounded-input bg-card border border-brand/40 font-mono text-sm font-extrabold text-brand shrink-0"
          >
            {profile.referralCode} <Copy className="w-4 h-4" />
          </button>
        </Card>
      )}

      {/* Orders History */}
      <Card className="space-y-3">
        <div className="flex items-center gap-2">
          <ShoppingBag className="w-5 h-5 text-brand" />
          <h3 className="text-base font-extrabold text-ink">Orders & Verification ({orders.length})</h3>
        </div>
        {orders.length === 0 ? (
          <p className="text-xs text-muted">No orders submitted yet.</p>
        ) : (
          <div className="divide-y divide-border">
            {orders.map((o) => (
              <div key={o.id} className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                <div>
                  <p className="text-sm font-extrabold text-ink">{o.itemTitle}</p>
                  <p className="text-xs text-muted font-mono">
                    {o.orderCode || o.id.slice(0, 8)} • UTR: {o.utrNumber} • {formatTimestamp(o.createdAt)}
                  </p>
                </div>
                <div className="flex items-center gap-2 shrink-0 tabular-nums">
                  <span className="text-sm font-extrabold text-ink">{formatInr(o.finalAmountInr)}</span>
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
          </div>
        )}
      </Card>

      {/* Test Attempts History */}
      <Card className="space-y-3">
        <div className="flex items-center gap-2">
          <Trophy className="w-5 h-5 text-warning" />
          <h3 className="text-base font-extrabold text-ink">MCQ Test History ({attempts.length})</h3>
        </div>
        {attempts.length === 0 ? (
          <p className="text-xs text-muted">Attempt a mock test inside any batch classroom to track your progress.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-border text-[10px] font-extrabold uppercase text-muted">
                  <th className="py-2 pr-3">Test</th>
                  <th className="py-2 px-3">Score</th>
                  <th className="py-2 px-3">Breakdown</th>
                  <th className="py-2 px-3">Time</th>
                  <th className="py-2 pl-3">Date</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {attempts.map((a) => (
                  <tr key={a.id}>
                    <td className="py-2.5 pr-3 font-bold text-ink">{a.testTitle}</td>
                    <td className="py-2.5 px-3 font-extrabold text-brand tabular-nums">
                      {a.scoreMarks}/{a.maxMarks} ({a.percentScore}%)
                    </td>
                    <td className="py-2.5 px-3 tabular-nums">
                      <span className="text-success font-bold">{a.correctCount}✓</span>{" "}
                      <span className="text-danger font-bold">{a.wrongCount}✗</span>{" "}
                      <span className="text-muted">{a.skippedCount}—</span>
                    </td>
                    <td className="py-2.5 px-3 text-slate tabular-nums">
                      {formatDuration(a.timeTakenSeconds)}
                    </td>
                    <td className="py-2.5 pl-3 text-muted whitespace-nowrap">
                      {formatTimestamp(a.createdAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      {/* Bookmarks */}
      <Card className="space-y-3">
        <div className="flex items-center gap-2">
          <Bookmark className="w-5 h-5 text-brand" />
          <h3 className="text-base font-extrabold text-ink">Saved Bookmarks ({bookmarks.length})</h3>
        </div>
        {bookmarks.length === 0 ? (
          <p className="text-xs text-muted">Save batches or notes to quickly revisit them here.</p>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {bookmarks.map((b) => (
              <Link
                key={b.id}
                href={b.itemType === "BATCH" ? `/batches/${b.noteId}` : `/notes/${b.noteId}`}
                className="p-3 rounded-input border border-border bg-canvas hover:border-brand/50 transition"
              >
                <Badge tone="neutral">{b.itemType || "NOTE"}</Badge>
                <p className="text-sm font-extrabold text-ink mt-1 truncate">{b.title}</p>
                <p className="text-xs text-muted truncate">{b.subject}</p>
              </Link>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
