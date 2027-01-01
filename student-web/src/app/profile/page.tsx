"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import {
  Bookmark,
  Copy,
  Edit3,
  Flame,
  Gift,
  LogIn,
  LogOut,
  MessageCircle,
  Moon,
  Share2,
  ShieldCheck,
  ShoppingBag,
  Sun,
  Target,
  Trophy,
} from "lucide-react";
import { collection, doc, getDocs, serverTimestamp, setDoc } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type { TestAttemptRecord } from "@/lib/types";
import { formatDuration, formatInr, formatTimestamp } from "@/lib/utils";
import { SUPPORT_CONFIG, type LegalTopicKey } from "@/lib/androidParity";
import { LegalModal } from "@/components/LegalModal";
import { Badge, Button, Card, EmptyState, Field, Input, Modal, SectionHeader } from "@/components/ui";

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
    isDark,
    toggleTheme,
    openAuthModal,
    logout,
    toast,
  } = useApp();

  const [attempts, setAttempts] = useState<TestAttemptRecord[]>([]);
  const [editOpen, setEditOpen] = useState(false);
  const [editName, setEditName] = useState("");
  const [editPhone, setEditPhone] = useState("");
  const [savingProfile, setSavingProfile] = useState(false);
  const [legalTopic, setLegalTopic] = useState<LegalTopicKey | null>(null);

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

  const openEdit = () => {
    setEditName(profile?.displayName || user?.displayName || "");
    setEditPhone(profile?.phoneE164 || "");
    setEditOpen(true);
  };

  const handleSaveProfile = async () => {
    const db = getClientDb();
    if (!db || !user) return;
    if (!editName.trim()) {
      toast("Display name cannot be empty.", "error");
      return;
    }
    setSavingProfile(true);
    try {
      await setDoc(
        doc(db, "users", user.uid),
        {
          displayName: editName.trim().slice(0, 80),
          phoneE164: editPhone.trim().slice(0, 20),
          updatedAt: serverTimestamp(),
        },
        { merge: true }
      );
      toast("Profile updated!");
      setEditOpen(false);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Could not save profile", "error");
    } finally {
      setSavingProfile(false);
    }
  };

  const handleShareReferral = async (code: string) => {
    const text = `Join DevSam Academy using my referral code ${code} and get instant checkout savings! https://gurukul-web-wheat.vercel.app`;
    if (typeof navigator !== "undefined" && typeof navigator.share === "function") {
      try {
        await navigator.share({ title: "DevSam Academy Referral", text });
        return;
      } catch {
        // user cancelled share — ignore
      }
    }
    window.open(`https://wa.me/?text=${encodeURIComponent(text)}`, "_blank", "noopener,noreferrer");
  };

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
        subtitle="Account settings, streak progress, referral code, orders, and support policies."
        action={
          <div className="flex items-center gap-2">
            <Button variant="secondary" size="sm" onClick={openEdit}>
              <Edit3 className="w-4 h-4" /> Edit Profile
            </Button>
            <Button variant="secondary" size="sm" onClick={() => void logout()}>
              <LogOut className="w-4 h-4" /> Sign Out
            </Button>
          </div>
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
            {profile?.phoneE164 && (
              <p className="text-xs font-mono text-slate mt-0.5">{profile.phoneE164}</p>
            )}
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
            {preferredLanguage === "hi" ? "हिंदी" : "English"}
          </Button>
          <Button variant="secondary" size="sm" onClick={toggleTheme}>
            {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            {isDark ? "Light" : "Dark"}
          </Button>
        </div>
      </Card>

      {/* Referral Card with Copy + Share */}
      {profile?.referralCode && (
        <Card className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-brand/30 bg-brand-soft/45">
          <div className="flex items-start gap-3">
            <div className="w-11 h-11 rounded-input bg-brand text-white flex items-center justify-center shrink-0">
              <Gift className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-base font-extrabold text-ink">Share Your Referral Code</h3>
              <p className="text-xs text-slate">
                Friends save up to {SUPPORT_CONFIG.referralDiscountPercent}% when applying your code at checkout.
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2 shrink-0 flex-wrap">
            <button
              type="button"
              onClick={() => {
                navigator.clipboard?.writeText(profile.referralCode);
                toast(`Copied referral code: ${profile.referralCode}`);
              }}
              className="press-scale inline-flex items-center gap-2 h-11 px-4 rounded-input bg-card border border-brand/40 font-mono text-sm font-extrabold text-brand"
            >
              {profile.referralCode} <Copy className="w-4 h-4" />
            </button>
            <Button
              variant="primary"
              className="h-11"
              onClick={() => void handleShareReferral(profile.referralCode)}
            >
              <Share2 className="w-4 h-4" /> Share
            </Button>
          </div>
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
                    {o.orderCode || o.id.slice(0, 8)} • UTR: {o.utrNumber || "—"} • {formatTimestamp(o.createdAt)}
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
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Bookmark className="w-5 h-5 text-brand" />
            <h3 className="text-base font-extrabold text-ink">Saved Bookmarks ({bookmarks.length})</h3>
          </div>
          <Link href="/classroom?tab=saved" className="text-xs font-extrabold text-brand hover:underline">
            Manage in My Classes →
          </Link>
        </div>
        {bookmarks.length === 0 ? (
          <p className="text-xs text-muted">Save batches or notes to quickly revisit them here.</p>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            {bookmarks.slice(0, 6).map((b) => (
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

      {/* Legal, Policies & WhatsApp Support (mirrors Android ProfileScreen) */}
      <Card className="space-y-3">
        <div className="flex items-center gap-2">
          <ShieldCheck className="w-5 h-5 text-success" />
          <h3 className="text-base font-extrabold text-ink">Help & Policies</h3>
        </div>
        <div className="flex flex-wrap gap-2">
          {(["about", "privacy", "terms", "refund", "contact"] as LegalTopicKey[]).map((key) => (
            <Button key={key} variant="secondary" size="sm" onClick={() => setLegalTopic(key)}>
              <span className="capitalize">{key === "refund" ? "Refund Policy" : key}</span>
            </Button>
          ))}
          <a
            href={`https://wa.me/${SUPPORT_CONFIG.whatsappDigits}`}
            target="_blank"
            rel="noopener noreferrer"
            className="press-scale inline-flex items-center gap-1.5 h-9 px-3.5 rounded-lg bg-whatsapp text-white text-xs font-extrabold hover:opacity-90"
          >
            <MessageCircle className="w-4 h-4" /> WhatsApp Support
          </a>
        </div>
      </Card>

      {/* Edit Profile Modal */}
      <Modal
        open={editOpen}
        onClose={() => setEditOpen(false)}
        title="Edit Profile"
        subtitle="Changes sync directly to your Android & Web account"
        maxWidth="max-w-md"
      >
        <div className="space-y-4">
          <Field label="Display Name" required>
            <Input value={editName} onChange={(e) => setEditName(e.target.value)} placeholder="Your full name" />
          </Field>
          <Field label="Phone Number" hint="Optional (e.g. +91 98765 43210)">
            <Input value={editPhone} onChange={(e) => setEditPhone(e.target.value)} placeholder="+91 ..." />
          </Field>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" onClick={() => setEditOpen(false)}>Cancel</Button>
            <Button variant="primary" loading={savingProfile} onClick={() => void handleSaveProfile()}>
              Save Changes
            </Button>
          </div>
        </div>
      </Modal>

      <LegalModal topic={legalTopic} onClose={() => setLegalTopic(null)} />
    </div>
  );
}
