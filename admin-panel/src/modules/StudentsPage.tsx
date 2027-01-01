"use client";

import React, { useMemo, useState } from "react";
import {
  Search,
  Users,
  Eye,
  Plus,
  Trash2,
  Flame,
  Trophy,
  BookOpen,
  Download,
} from "lucide-react";
import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  serverTimestamp,
  setDoc,
} from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type {
  BatchItem,
  EnrollmentRecord,
  StandaloneNote,
  TestAttemptRecord,
  UserProfile,
} from "../lib/types";
import { exportRowsToCsv, formatDuration, formatTimestamp } from "../lib/utils";
import {
  Badge,
  Button,
  Card,
  Drawer,
  EmptyState,
  Field,
  Input,
  SectionHeader,
  Select,
} from "../components/ui";

interface StudentsPageProps {
  students: UserProfile[];
  batches: BatchItem[];
  notes: StandaloneNote[];
  loading: boolean;
}

export const StudentsPage: React.FC<StudentsPageProps> = ({
  students,
  batches,
  notes,
  loading,
}) => {
  const { toast } = useAdmin();
  const [search, setSearch] = useState("");
  const [selected, setSelected] = useState<UserProfile | null>(null);
  const [enrollments, setEnrollments] = useState<EnrollmentRecord[]>([]);
  const [attempts, setAttempts] = useState<TestAttemptRecord[]>([]);
  const [detailLoading, setDetailLoading] = useState(false);

  const [grantType, setGrantType] = useState<"COURSE" | "NOTE">("COURSE");
  const [grantItemId, setGrantItemId] = useState("");
  const [busy, setBusy] = useState(false);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return students;
    return students.filter(
      (s) =>
        (s.displayName || "").toLowerCase().includes(q) ||
        (s.email || "").toLowerCase().includes(q) ||
        (s.phoneE164 || "").toLowerCase().includes(q) ||
        (s.selectedGoalLabel || "").toLowerCase().includes(q) ||
        s.id.toLowerCase().includes(q)
    );
  }, [students, search]);

  const openStudent = async (student: UserProfile) => {
    setSelected(student);
    setGrantItemId(batches[0]?.id || "");
    setGrantType("COURSE");
    setDetailLoading(true);
    try {
      const db = requireDb();
      const [eSnap, aSnap] = await Promise.all([
        getDocs(collection(db, "users", student.id, "enrollments")),
        getDocs(collection(db, "users", student.id, "test_attempts")),
      ]);
      setEnrollments(
        eSnap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<EnrollmentRecord, "id">) }))
      );
      const attemptRows = aSnap.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<TestAttemptRecord, "id">),
      }));
      attemptRows.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      setAttempts(attemptRows);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load student details", "error");
    } finally {
      setDetailLoading(false);
    }
  };

  const handleGrantEnrollment = async () => {
    if (!selected || !grantItemId) {
      toast("Select a batch or note to grant.", "error");
      return;
    }
    const title =
      grantType === "COURSE"
        ? batches.find((b) => b.id === grantItemId)?.title || grantItemId
        : notes.find((n) => n.id === grantItemId)?.title || grantItemId;

    setBusy(true);
    try {
      const db = requireDb();
      await setDoc(
        doc(db, "users", selected.id, "enrollments", grantItemId),
        {
          itemId: grantItemId,
          itemType: grantType,
          title,
          completedLessonIds: [],
          completedDppIds: [],
          progressPercent: 0,
          enrolledAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
          grantedManuallyByAdmin: true,
        },
        { merge: true }
      );
      toast(`Granted "${title}" to ${selected.displayName || selected.email}`);
      await openStudent(selected);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to grant enrollment", "error");
    } finally {
      setBusy(false);
    }
  };

  const handleRevoke = async (enr: EnrollmentRecord) => {
    if (!selected) return;
    setBusy(true);
    try {
      const db = requireDb();
      await deleteDoc(doc(db, "users", selected.id, "enrollments", enr.id));
      toast(`Revoked "${enr.title}"`);
      setEnrollments((prev) => prev.filter((e) => e.id !== enr.id));
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to revoke enrollment", "error");
    } finally {
      setBusy(false);
    }
  };

  const handleExportCsv = () => {
    if (filtered.length === 0) {
      toast("No students to export in current filter.", "info");
      return;
    }
    const headers = [
      "Student Name",
      "Email",
      "Phone",
      "Exam Goal",
      "Category",
      "Language",
      "Streak Days",
      "Referral Code",
      "Joined At",
    ];
    const rows = filtered.map((s) => [
      s.displayName || "",
      s.email || "",
      s.phoneE164 || "",
      s.selectedGoalLabel || "",
      s.selectedCategory || "",
      s.preferredLanguage || "hi",
      s.streakDays ?? 0,
      s.referralCode || "",
      formatTimestamp(s.createdAt),
    ]);
    const dateSlug = new Date().toISOString().slice(0, 10);
    exportRowsToCsv(`devsam-students-${dateSlug}.csv`, headers, rows);
    toast(`Exported ${filtered.length} student${filtered.length === 1 ? "" : "s"} to CSV`);
  };

  return (
    <div className="space-y-5">
      <SectionHeader
        title="Students Directory"
        subtitle="Inspect student profiles, grant or revoke batch/note access, and review MCQ test history."
        action={
          <Button
            variant="secondary"
            onClick={handleExportCsv}
            disabled={filtered.length === 0}
          >
            <Download className="w-4 h-4" /> Export CSV ({filtered.length})
          </Button>
        }
      />

      <Card padded={false} className="overflow-hidden">
        <div className="p-4 border-b border-border flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
            <Input
              placeholder="Search name, email, phone, or exam goal..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="pl-9"
            />
          </div>
          <span className="text-xs font-bold text-muted tabular-nums">
            {filtered.length} student{filtered.length === 1 ? "" : "s"}
          </span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-sm text-muted">Loading students...</div>
        ) : filtered.length === 0 ? (
          <div className="p-6">
            <EmptyState
              icon={<Users className="w-6 h-6" />}
              title="No students found"
              description="Registered student accounts from the Android app will appear here."
            />
          </div>
        ) : (
          <>
            {/* Mobile Card List */}
            <div className="md:hidden divide-y divide-border">
              {filtered.map((s) => (
                <div key={s.id} className="p-4 flex items-center justify-between gap-3">
                  <div className="flex items-center gap-3 min-w-0">
                    {s.photoUrl ? (
                      <img
                        src={s.photoUrl}
                        alt={s.displayName || "Student"}
                        className="w-10 h-10 rounded-full object-cover border border-border shrink-0"
                        referrerPolicy="no-referrer"
                      />
                    ) : (
                      <div className="w-10 h-10 rounded-full bg-brand-soft text-brand font-extrabold text-xs flex items-center justify-center shrink-0">
                        {(s.displayName || s.email || "S").slice(0, 2).toUpperCase()}
                      </div>
                    )}
                    <div className="min-w-0">
                      <p className="text-sm font-extrabold text-ink truncate">
                        {s.displayName || "Unnamed Student"}
                      </p>
                      <p className="text-xs text-muted truncate">{s.email}</p>
                      <div className="flex items-center gap-2 mt-1 text-[11px] font-bold">
                        <span className="text-slate truncate">{s.selectedGoalLabel || s.selectedCategory || "—"}</span>
                        <span className="inline-flex items-center gap-0.5 text-warning tabular-nums shrink-0">
                          <Flame className="w-3 h-3" /> {s.streakDays || 0}d
                        </span>
                      </div>
                    </div>
                  </div>
                  <Button variant="secondary" size="sm" onClick={() => openStudent(s)} className="shrink-0">
                    <Eye className="w-3.5 h-3.5" />
                  </Button>
                </div>
              ))}
            </div>

            {/* Desktop Table */}
            <div className="hidden md:block overflow-x-auto">
              <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-well/70 border-b border-border text-[11px] font-extrabold uppercase tracking-wider text-muted">
                  <th className="px-4 py-3">Student</th>
                  <th className="px-4 py-3">Goal</th>
                  <th className="px-4 py-3">Language</th>
                  <th className="px-4 py-3">Streak</th>
                  <th className="px-4 py-3">Referral Code</th>
                  <th className="px-4 py-3 text-right">Details</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border text-sm">
                {filtered.map((s) => (
                  <tr key={s.id} className="hover:bg-canvas/70">
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-3">
                        {s.photoUrl ? (
                          <img
                            src={s.photoUrl}
                            alt={s.displayName || "Student"}
                            className="w-9 h-9 rounded-full object-cover border border-border shrink-0"
                            referrerPolicy="no-referrer"
                          />
                        ) : (
                          <div className="w-9 h-9 rounded-full bg-brand-soft text-brand font-extrabold text-xs flex items-center justify-center shrink-0">
                            {(s.displayName || s.email || "S").slice(0, 2).toUpperCase()}
                          </div>
                        )}
                        <div className="min-w-0">
                          <p className="font-extrabold text-ink truncate max-w-[200px]">
                            {s.displayName || "Unnamed Student"}
                          </p>
                          <p className="text-xs text-muted truncate max-w-[220px]">{s.email}</p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3 text-slate font-semibold">
                      {s.selectedGoalLabel || s.selectedCategory || "—"}
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone="neutral">{s.preferredLanguage || "hi"}</Badge>
                    </td>
                    <td className="px-4 py-3 tabular-nums">
                      <span className="inline-flex items-center gap-1 font-bold text-warning">
                        <Flame className="w-3.5 h-3.5" /> {s.streakDays || 0}d
                      </span>
                    </td>
                    <td className="px-4 py-3 font-mono text-xs text-slate">
                      {s.referralCode || "—"}
                    </td>
                    <td className="px-4 py-3 text-right">
                      <Button variant="secondary" size="sm" onClick={() => openStudent(s)}>
                        <Eye className="w-3.5 h-3.5" /> Inspect
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          </>
        )}
      </Card>

      <Drawer
        open={!!selected}
        onClose={() => setSelected(null)}
        title={selected?.displayName || "Student Profile"}
        subtitle={selected?.email || ""}
        width="lg"
      >
        {selected && (
          <div className="space-y-5">
            <Card className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
              <div>
                <p className="font-bold text-muted uppercase">Goal</p>
                <p className="font-extrabold text-ink mt-0.5">
                  {selected.selectedGoalLabel || selected.selectedCategory || "—"}
                </p>
              </div>
              <div>
                <p className="font-bold text-muted uppercase">Phone</p>
                <p className="font-extrabold text-ink mt-0.5 font-mono">
                  {selected.phoneE164 || "—"}
                </p>
              </div>
              <div>
                <p className="font-bold text-muted uppercase">Streak</p>
                <p className="font-extrabold text-warning mt-0.5">
                  {selected.streakDays || 0} days
                </p>
              </div>
              <div>
                <p className="font-bold text-muted uppercase">Joined</p>
                <p className="font-extrabold text-ink mt-0.5">
                  {formatTimestamp(selected.createdAt)}
                </p>
              </div>
            </Card>

            {/* Manual Grant */}
            <Card className="space-y-3 bg-canvas">
              <div className="flex items-center gap-2">
                <BookOpen className="w-4 h-4 text-brand" />
                <h3 className="text-sm font-extrabold text-ink">Grant Batch or Note Access</h3>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 items-end">
                <Field label="Type">
                  <Select
                    value={grantType}
                    onChange={(e) => {
                      const next = e.target.value as "COURSE" | "NOTE";
                      setGrantType(next);
                      setGrantItemId(
                        next === "COURSE" ? batches[0]?.id || "" : notes[0]?.id || ""
                      );
                    }}
                  >
                    <option value="COURSE">Batch / Course</option>
                    <option value="NOTE">Standalone Note</option>
                  </Select>
                </Field>
                <Field label="Select Item" className="sm:col-span-2">
                  <Select
                    value={grantItemId}
                    onChange={(e) => setGrantItemId(e.target.value)}
                  >
                    {grantType === "COURSE"
                      ? batches.map((b) => (
                          <option key={b.id} value={b.id}>
                            {b.title}
                          </option>
                        ))
                      : notes.map((n) => (
                          <option key={n.id} value={n.id}>
                            {n.title}
                          </option>
                        ))}
                  </Select>
                </Field>
              </div>
              <Button variant="primary" size="sm" onClick={handleGrantEnrollment} loading={busy}>
                <Plus className="w-3.5 h-3.5" /> Grant Access
              </Button>
            </Card>

            {/* Enrollments list */}
            <div className="space-y-2.5">
              <h3 className="text-sm font-extrabold text-ink">
                Enrollments ({enrollments.length})
              </h3>
              {detailLoading ? (
                <p className="text-xs text-muted">Loading enrollments…</p>
              ) : enrollments.length === 0 ? (
                <p className="text-xs text-muted">No active enrollments yet.</p>
              ) : (
                <div className="space-y-2">
                  {enrollments.map((enr) => (
                    <div
                      key={enr.id}
                      className="flex items-center justify-between gap-3 p-3 rounded-input border border-border bg-card"
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-2">
                          <p className="text-sm font-bold text-ink truncate">
                            {enr.title || enr.itemId}
                          </p>
                          <Badge tone="neutral">{enr.itemType}</Badge>
                        </div>
                        <p className="text-xs text-muted mt-0.5 tabular-nums">
                          Progress: {enr.progressPercent || 0}% • Enrolled{" "}
                          {formatTimestamp(enr.enrolledAt)}
                        </p>
                      </div>
                      <Button
                        variant="danger"
                        size="sm"
                        disabled={busy}
                        onClick={() => handleRevoke(enr)}
                      >
                        <Trash2 className="w-3.5 h-3.5" /> Revoke
                      </Button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* Test Attempts history */}
            <div className="space-y-2.5">
              <div className="flex items-center gap-2">
                <Trophy className="w-4 h-4 text-warning" />
                <h3 className="text-sm font-extrabold text-ink">
                  MCQ Test Attempts ({attempts.length})
                </h3>
              </div>
              {detailLoading ? (
                <p className="text-xs text-muted">Loading test history…</p>
              ) : attempts.length === 0 ? (
                <p className="text-xs text-muted">No MCQ test attempts recorded yet.</p>
              ) : (
                <div className="overflow-x-auto rounded-input border border-border">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-well/70 border-b border-border text-[10px] font-extrabold uppercase text-muted">
                        <th className="px-3 py-2">Test</th>
                        <th className="px-3 py-2">Score</th>
                        <th className="px-3 py-2">Accuracy</th>
                        <th className="px-3 py-2">Time</th>
                        <th className="px-3 py-2">Date</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-border">
                      {attempts.map((a) => (
                        <tr key={a.id}>
                          <td className="px-3 py-2 font-bold text-ink">{a.testTitle}</td>
                          <td className="px-3 py-2 font-extrabold tabular-nums text-ink">
                            {a.scoreMarks}/{a.maxMarks} ({a.percentScore}%)
                          </td>
                          <td className="px-3 py-2 tabular-nums text-slate">
                            <span className="text-success font-bold">{a.correctCount}✓</span>{" "}
                            <span className="text-danger font-bold">{a.wrongCount}✗</span>{" "}
                            <span className="text-muted">{a.skippedCount}—</span>
                          </td>
                          <td className="px-3 py-2 tabular-nums text-slate">
                            {formatDuration(a.timeTakenSeconds)}
                          </td>
                          <td className="px-3 py-2 text-muted whitespace-nowrap">
                            {formatTimestamp(a.createdAt)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>
        )}
      </Drawer>
    </div>
  );
};
