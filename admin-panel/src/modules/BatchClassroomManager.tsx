"use client";

import React, { useEffect, useState } from "react";
import {
  Plus,
  Edit3,
  Trash2,
  Play,
  X,
} from "lucide-react";
import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  setDoc,
  writeBatch,
} from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import type {
  ChapterNode,
  LectureAttachment,
  LectureNode,
  LiveSessionNode,
  SubjectNode,
  BatchItem,
} from "../lib/types";
import {
  dateTimeLocalToMillis,
  extractYoutubeVideoId,
  formatDuration,
  formatIstDateTime,
  isSafeHttpUrl,
  millisToDateTimeLocal,
  slugifyId,
  youtubeThumbnail,
} from "../lib/utils";
import { useAdmin } from "../lib/auth";
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  Drawer,
  EmptyState,
  Field,
  Input,
  Select,
  SkeletonRows,
  Switch,
  Textarea,
} from "../components/ui";
import { McqTestsManager } from "./McqTestsManager";
import { LegacyChaptersTab } from "./LegacyChaptersTab";

type TabKey = "syllabus" | "live" | "tests" | "legacy";

export const BatchClassroomManager: React.FC<{
  batch: BatchItem;
  onBack: () => void;
}> = ({ batch, onBack }) => {
  const { toast } = useAdmin();
  const [tab, setTab] = useState<TabKey>("syllabus");

  // Syllabus Tree State
  const [subjects, setSubjects] = useState<SubjectNode[]>([]);
  const [selectedSubject, setSelectedSubject] = useState<SubjectNode | null>(null);
  const [chapters, setChapters] = useState<ChapterNode[]>([]);
  const [selectedChapter, setSelectedChapter] = useState<ChapterNode | null>(null);
  const [lectures, setLectures] = useState<LectureNode[]>([]);
  const [loadingSubjects, setLoadingSubjects] = useState(true);
  const [loadingChapters, setLoadingChapters] = useState(false);
  const [loadingLectures, setLoadingLectures] = useState(false);

  // Live Sessions State
  const [liveSessions, setLiveSessions] = useState<LiveSessionNode[]>([]);
  const [loadingLive, setLoadingLive] = useState(false);

  // Drawers
  const [subjectDrawer, setSubjectDrawer] = useState<Partial<SubjectNode> | null>(null);
  const [chapterDrawer, setChapterDrawer] = useState<Partial<ChapterNode> | null>(null);
  const [lectureDrawer, setLectureDrawer] = useState<Partial<LectureNode> | null>(null);
  const [liveDrawer, setLiveDrawer] = useState<Partial<LiveSessionNode> | null>(null);
  const [saving, setSaving] = useState(false);

  // Delete confirm
  const [pendingDelete, setPendingDelete] = useState<{
    label: string;
    run: () => Promise<void>;
  } | null>(null);

  const loadSubjects = async () => {
    setLoadingSubjects(true);
    try {
      const snap = await getDocs(collection(requireDb(), "batches", batch.id, "subjects"));
      const list = snap.docs
        .map((d) => ({ ...(d.data() as SubjectNode), id: d.id, batchId: batch.id }))
        .sort(
          (a, b) =>
            (Number(a.orderIndex) || 0) - (Number(b.orderIndex) || 0) ||
            (a.title || "").localeCompare(b.title || "")
        );
      setSubjects(list);
      if (selectedSubject) {
        setSelectedSubject(list.find((s) => s.id === selectedSubject.id) || list[0] || null);
      } else {
        setSelectedSubject(list[0] || null);
      }
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to load subjects", "error");
    } finally {
      setLoadingSubjects(false);
    }
  };

  const loadChapters = async (subjectId: string) => {
    setLoadingChapters(true);
    try {
      const snap = await getDocs(
        collection(requireDb(), "batches", batch.id, "subjects", subjectId, "chapters")
      );
      const list = snap.docs
        .map((d) => ({
          ...(d.data() as ChapterNode),
          id: d.id,
          subjectId,
          batchId: batch.id,
        }))
        .sort(
          (a, b) =>
            (Number(a.orderIndex) || 0) - (Number(b.orderIndex) || 0) ||
            (a.title || "").localeCompare(b.title || "")
        );
      setChapters(list);
      setSelectedChapter((prev) => list.find((c) => c.id === prev?.id) || list[0] || null);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to load chapters", "error");
    } finally {
      setLoadingChapters(false);
    }
  };

  const loadLectures = async (subjectId: string, chapterId: string) => {
    setLoadingLectures(true);
    try {
      const snap = await getDocs(
        collection(
          requireDb(),
          "batches",
          batch.id,
          "subjects",
          subjectId,
          "chapters",
          chapterId,
          "lectures"
        )
      );
      const list = snap.docs
        .map((d) => ({
          ...(d.data() as LectureNode),
          id: d.id,
          chapterId,
          subjectId,
          batchId: batch.id,
        }))
        .sort(
          (a, b) =>
            (Number(a.orderIndex) || 0) - (Number(b.orderIndex) || 0) ||
            (a.title || "").localeCompare(b.title || "")
        );
      setLectures(list);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to load lectures", "error");
    } finally {
      setLoadingLectures(false);
    }
  };

  const loadLiveSessions = async () => {
    setLoadingLive(true);
    try {
      const snap = await getDocs(collection(requireDb(), "batches", batch.id, "live_sessions"));
      const list = snap.docs
        .map((d) => ({ ...(d.data() as LiveSessionNode), id: d.id, batchId: batch.id }))
        .sort(
          (a, b) => (Number(b.scheduledStartMillis) || 0) - (Number(a.scheduledStartMillis) || 0)
        );
      setLiveSessions(list);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to load live sessions", "error");
    } finally {
      setLoadingLive(false);
    }
  };

  useEffect(() => {
    loadSubjects();
    loadLiveSessions();
  }, [batch.id]);

  useEffect(() => {
    if (selectedSubject) loadChapters(selectedSubject.id);
    else {
      setChapters([]);
      setSelectedChapter(null);
    }
  }, [selectedSubject?.id]);

  useEffect(() => {
    if (selectedSubject && selectedChapter) loadLectures(selectedSubject.id, selectedChapter.id);
    else setLectures([]);
  }, [selectedSubject?.id, selectedChapter?.id]);

  /** Recomputes accurate chapter/lecture/PDF rollups on parent Subject & Chapter docs. */
  const recomputeCounts = async (subjectId: string, chapterId?: string) => {
    const db = requireDb();
    const chSnap = await getDocs(collection(db, "batches", batch.id, "subjects", subjectId, "chapters"));
    let totalLectures = 0;
    let totalPdfs = 0;
    const wb = writeBatch(db);
    for (const chDoc of chSnap.docs) {
      const lecSnap = await getDocs(
        collection(db, "batches", batch.id, "subjects", subjectId, "chapters", chDoc.id, "lectures")
      );
      const lecCount = lecSnap.size;
      const pdfCount = lecSnap.docs.reduce((sum, ld) => {
        const atts = (ld.data().attachments || []) as LectureAttachment[];
        return sum + atts.length;
      }, 0);
      totalLectures += lecCount;
      totalPdfs += pdfCount;
      if (!chapterId || chDoc.id === chapterId) {
        wb.update(chDoc.ref, { lectureCount: lecCount, pdfCount });
      }
    }
    wb.update(doc(db, "batches", batch.id, "subjects", subjectId), {
      chapterCount: chSnap.size,
      lectureCount: totalLectures,
      pdfCount: totalPdfs,
      latestUpdatedAtMillis: Date.now(),
    });
    await wb.commit();
  };

  const saveSubject = async () => {
    if (!subjectDrawer?.title?.trim()) return toast("Subject title is required.", "error");
    setSaving(true);
    try {
      const id = subjectDrawer.id || slugifyId(subjectDrawer.title, "sub");
      await setDoc(doc(requireDb(), "batches", batch.id, "subjects", id), {
        batchId: batch.id,
        title: subjectDrawer.title.trim(),
        iconKey: (subjectDrawer.iconKey || "books").trim(),
        orderIndex: Number(subjectDrawer.orderIndex) || subjects.length + 1,
        chapterCount: Number(subjectDrawer.chapterCount) || 0,
        lectureCount: Number(subjectDrawer.lectureCount) || 0,
        pdfCount: Number(subjectDrawer.pdfCount) || 0,
        latestUpdatedAtMillis: Date.now(),
      });
      toast("Subject saved!");
      setSubjectDrawer(null);
      await loadSubjects();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Save failed", "error");
    } finally {
      setSaving(false);
    }
  };

  const saveChapter = async () => {
    if (!selectedSubject || !chapterDrawer?.title?.trim()) {
      return toast("Chapter title is required.", "error");
    }
    setSaving(true);
    try {
      const id = chapterDrawer.id || slugifyId(chapterDrawer.title, "ch");
      await setDoc(
        doc(requireDb(), "batches", batch.id, "subjects", selectedSubject.id, "chapters", id),
        {
          batchId: batch.id,
          subjectId: selectedSubject.id,
          title: chapterDrawer.title.trim(),
          orderIndex: Number(chapterDrawer.orderIndex) || chapters.length + 1,
          lectureCount: Number(chapterDrawer.lectureCount) || 0,
          pdfCount: Number(chapterDrawer.pdfCount) || 0,
          isNew: Boolean(chapterDrawer.isNew),
          releasedAtMillis: chapterDrawer.releasedAtMillis || Date.now(),
        }
      );
      await recomputeCounts(selectedSubject.id);
      toast("Chapter saved!");
      setChapterDrawer(null);
      await loadSubjects();
      await loadChapters(selectedSubject.id);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Save failed", "error");
    } finally {
      setSaving(false);
    }
  };

  const toggleChapterNewFlag = async (ch: ChapterNode) => {
    if (!selectedSubject) return;
    try {
      await setDoc(
        doc(requireDb(), "batches", batch.id, "subjects", selectedSubject.id, "chapters", ch.id),
        { ...ch, isNew: !ch.isNew, releasedAtMillis: !ch.isNew ? Date.now() : ch.releasedAtMillis }
      );
      toast(!ch.isNew ? "Marked NEW — alert live on Home & Notices!" : "Removed NEW badge");
      await loadChapters(selectedSubject.id);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Update failed", "error");
    }
  };

  const saveLecture = async () => {
    if (!selectedSubject || !selectedChapter || !lectureDrawer?.title?.trim()) {
      return toast("Lecture title is required.", "error");
    }
    const ytId = extractYoutubeVideoId(lectureDrawer.youtubeId || "", lectureDrawer.youtubeUrl || "");
    const cleanAttachments = (lectureDrawer.attachments || [])
      .filter((a) => a.title.trim() && a.url.trim())
      .map((a) => ({
        title: a.title.trim(),
        type: a.type || "PDF",
        url: a.url.trim(),
        sizeLabel: a.sizeLabel.trim() || "PDF",
      }));
    if (cleanAttachments.some((a) => !isSafeHttpUrl(a.url))) {
      return toast("Attachment URLs must start with http:// or https://", "error");
    }
    setSaving(true);
    try {
      const id = lectureDrawer.id || slugifyId(lectureDrawer.title, "lec");
      await setDoc(
        doc(
          requireDb(),
          "batches",
          batch.id,
          "subjects",
          selectedSubject.id,
          "chapters",
          selectedChapter.id,
          "lectures",
          id
        ),
        {
          batchId: batch.id,
          subjectId: selectedSubject.id,
          subjectName: selectedSubject.title,
          chapterId: selectedChapter.id,
          chapterTitle: selectedChapter.title,
          title: lectureDrawer.title.trim(),
          description: (lectureDrawer.description || "").trim(),
          teacherName: (lectureDrawer.teacherName || "DevSam Faculty").trim(),
          orderIndex: Number(lectureDrawer.orderIndex) || lectures.length + 1,
          durationSeconds: Number(lectureDrawer.durationSeconds) || 0,
          youtubeId: ytId,
          youtubeUrl: (lectureDrawer.youtubeUrl || "").trim(),
          thumbnailUrl: lectureDrawer.thumbnailUrl?.trim() || youtubeThumbnail(ytId),
          isLive: Boolean(lectureDrawer.isLive),
          isFreePreview: Boolean(lectureDrawer.isFreePreview),
          releasedAtMillis: lectureDrawer.releasedAtMillis || Date.now(),
          attachments: cleanAttachments,
        }
      );
      await recomputeCounts(selectedSubject.id, selectedChapter.id);
      toast("Lecture saved & counts updated!");
      setLectureDrawer(null);
      await loadSubjects();
      await loadChapters(selectedSubject.id);
      await loadLectures(selectedSubject.id, selectedChapter.id);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Save failed", "error");
    } finally {
      setSaving(false);
    }
  };

  const saveLiveSession = async () => {
    if (!liveDrawer?.title?.trim()) return toast("Live session title is required.", "error");
    const ytId = extractYoutubeVideoId(liveDrawer.youtubeId || "", liveDrawer.youtubeUrl || "");
    setSaving(true);
    try {
      const id = liveDrawer.id || slugifyId(liveDrawer.title, "live");
      await setDoc(doc(requireDb(), "batches", batch.id, "live_sessions", id), {
        batchId: batch.id,
        title: liveDrawer.title.trim(),
        subjectName: (liveDrawer.subjectName || "").trim(),
        teacherName: (liveDrawer.teacherName || "DevSam Faculty").trim(),
        youtubeId: ytId,
        youtubeUrl: (liveDrawer.youtubeUrl || "").trim(),
        thumbnailUrl: liveDrawer.thumbnailUrl?.trim() || youtubeThumbnail(ytId),
        status: liveDrawer.status || "UPCOMING",
        scheduledStartMillis: Number(liveDrawer.scheduledStartMillis) || Date.now(),
        isChatEnabled: liveDrawer.isChatEnabled !== false,
      });
      toast("Live session saved!");
      setLiveDrawer(null);
      await loadLiveSessions();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Save failed", "error");
    } finally {
      setSaving(false);
    }
  };

  const quickSetLiveStatus = async (s: LiveSessionNode, status: LiveSessionNode["status"]) => {
    try {
      await setDoc(doc(requireDb(), "batches", batch.id, "live_sessions", s.id), { ...s, status });
      toast(`Session marked ${status}`);
      await loadLiveSessions();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to update status", "error");
    }
  };

  const liveLecturePreviewYt = lectureDrawer
    ? extractYoutubeVideoId(lectureDrawer.youtubeId || "", lectureDrawer.youtubeUrl || "")
    : "";
  const liveSessionPreviewYt = liveDrawer
    ? extractYoutubeVideoId(liveDrawer.youtubeId || "", liveDrawer.youtubeUrl || "")
    : "";

  return (
    <div className="space-y-5 animate-fade-up">
      {/* Header breadcrumb */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <button
            onClick={onBack}
            className="text-xs font-extrabold text-brand hover:underline mb-1 inline-flex items-center gap-1"
          >
            ← Back to all batches
          </button>
          <h1 className="text-2xl font-extrabold text-ink">{batch.title}</h1>
          <p className="text-xs text-muted mt-0.5">
            {batch.classTag} • {batch.board} • {batch.medium} • Classroom ID:{" "}
            <code className="font-mono text-slate">{batch.id}</code>
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-1 p-1 rounded-input border border-border-strong bg-well">
          {(
            [
              ["syllabus", "Syllabus Tree"],
              ["live", `Live Classes (${liveSessions.filter((l) => l.status === "LIVE").length} Live)`],
              ["tests", "MCQ Tests"],
              ["legacy", "Legacy Chapters"],
            ] as const
          ).map(([key, label]) => (
            <button
              key={key}
              onClick={() => setTab(key)}
              className={`px-3.5 h-9 rounded-lg text-xs font-extrabold transition ${
                tab === key ? "bg-card text-ink border border-border" : "text-muted hover:text-ink"
              }`}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      {/* TAB 1: SYLLABUS TREE */}
      {tab === "syllabus" && (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
          {/* Column 1: Subjects */}
          <Card className="lg:col-span-3 flex flex-col gap-3" padded={false}>
            <div className="flex items-center justify-between p-4 border-b border-border">
              <div>
                <h3 className="text-sm font-extrabold text-ink">1. Subjects</h3>
                <p className="text-[11px] text-muted">{subjects.length} folders</p>
              </div>
              <Button
                size="sm"
                variant="primary"
                onClick={() => setSubjectDrawer({ title: "", iconKey: "books", orderIndex: subjects.length + 1 })}
              >
                <Plus className="w-3.5 h-3.5" /> Add
              </Button>
            </div>
            <div className="p-2 space-y-1 max-h-[560px] overflow-y-auto">
              {loadingSubjects ? (
                <SkeletonRows count={3} />
              ) : subjects.length === 0 ? (
                <p className="text-xs text-muted text-center py-8 px-3">
                  No subjects yet. Add History, Physics, Maths, etc.
                </p>
              ) : (
                subjects.map((sub) => {
                  const active = selectedSubject?.id === sub.id;
                  return (
                    <div
                      key={sub.id}
                      onClick={() => setSelectedSubject(sub)}
                      className={`group flex items-center gap-2 p-2.5 rounded-input cursor-pointer border transition ${
                        active ? "bg-brand-soft border-brand/30" : "border-transparent hover:bg-well"
                      }`}
                    >
                      <div className="min-w-0 flex-1">
                        <p className={`text-sm font-bold truncate ${active ? "text-brand" : "text-ink"}`}>
                          {sub.orderIndex}. {sub.title}
                        </p>
                        <p className="text-[11px] text-muted">
                          {sub.chapterCount} ch • {sub.lectureCount} lec • {sub.pdfCount} pdf
                        </p>
                      </div>
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          setSubjectDrawer(sub);
                        }}
                        className="p-1.5 rounded-lg text-muted hover:text-ink hover:bg-card"
                        title="Edit subject"
                      >
                        <Edit3 className="w-3.5 h-3.5" />
                      </button>
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          setPendingDelete({
                            label: `subject "${sub.title}"`,
                            run: async () => {
                              await deleteDoc(doc(requireDb(), "batches", batch.id, "subjects", sub.id));
                              toast("Subject deleted");
                              await loadSubjects();
                            },
                          });
                        }}
                        className="p-1.5 rounded-lg text-muted hover:text-danger hover:bg-danger-soft"
                        title="Delete subject"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  );
                })
              )}
            </div>
          </Card>

          {/* Column 2: Chapters */}
          <Card className="lg:col-span-4 flex flex-col gap-3" padded={false}>
            <div className="flex items-center justify-between p-4 border-b border-border">
              <div className="min-w-0">
                <h3 className="text-sm font-extrabold text-ink truncate">
                  2. Chapters {selectedSubject ? `• ${selectedSubject.title}` : ""}
                </h3>
                <p className="text-[11px] text-muted">Toggle NEW to trigger student alerts</p>
              </div>
              <Button
                size="sm"
                variant="primary"
                disabled={!selectedSubject}
                onClick={() =>
                  setChapterDrawer({
                    title: "",
                    orderIndex: chapters.length + 1,
                    isNew: true,
                    releasedAtMillis: Date.now(),
                  })
                }
              >
                <Plus className="w-3.5 h-3.5" /> Add
              </Button>
            </div>
            <div className="p-2 space-y-1.5 max-h-[560px] overflow-y-auto">
              {!selectedSubject ? (
                <p className="text-xs text-muted text-center py-8">Select a subject first.</p>
              ) : loadingChapters ? (
                <SkeletonRows count={3} />
              ) : chapters.length === 0 ? (
                <p className="text-xs text-muted text-center py-8 px-3">
                  No chapters inside {selectedSubject.title} yet.
                </p>
              ) : (
                chapters.map((ch) => {
                  const active = selectedChapter?.id === ch.id;
                  return (
                    <div
                      key={ch.id}
                      onClick={() => setSelectedChapter(ch)}
                      className={`p-3 rounded-input cursor-pointer border transition ${
                        active ? "bg-brand-soft border-brand/30" : "border-border/60 hover:bg-well"
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2">
                        <p className={`text-sm font-bold leading-snug ${active ? "text-brand" : "text-ink"}`}>
                          {ch.orderIndex}. {ch.title}
                        </p>
                        <button
                          onClick={(e) => {
                            e.stopPropagation();
                            toggleChapterNewFlag(ch);
                          }}
                          title="Toggle NEW alert badge"
                          className={`px-2 py-0.5 rounded-full text-[10px] font-extrabold uppercase shrink-0 border ${
                            ch.isNew
                              ? "bg-success-soft text-success border-success/30"
                              : "bg-well text-muted border-border"
                          }`}
                        >
                          {ch.isNew ? "NEW ✓" : "Mark New"}
                        </button>
                      </div>
                      <div className="flex items-center justify-between mt-2">
                        <p className="text-[11px] text-muted">
                          {ch.lectureCount} lectures • {ch.pdfCount} PDFs
                        </p>
                        <div className="flex items-center gap-1">
                          <button
                            onClick={(e) => {
                              e.stopPropagation();
                              setChapterDrawer(ch);
                            }}
                            className="p-1 rounded-md text-muted hover:text-ink hover:bg-card"
                          >
                            <Edit3 className="w-3.5 h-3.5" />
                          </button>
                          <button
                            onClick={(e) => {
                              e.stopPropagation();
                              setPendingDelete({
                                label: `chapter "${ch.title}"`,
                                run: async () => {
                                  await deleteDoc(
                                    doc(requireDb(), "batches", batch.id, "subjects", selectedSubject.id, "chapters", ch.id)
                                  );
                                  await recomputeCounts(selectedSubject.id);
                                  toast("Chapter deleted");
                                  await loadSubjects();
                                  await loadChapters(selectedSubject.id);
                                },
                              });
                            }}
                            className="p-1 rounded-md text-muted hover:text-danger hover:bg-danger-soft"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </Card>

          {/* Column 3: Lectures */}
          <Card className="lg:col-span-5 flex flex-col gap-3" padded={false}>
            <div className="flex items-center justify-between p-4 border-b border-border">
              <div className="min-w-0">
                <h3 className="text-sm font-extrabold text-ink truncate">
                  3. Lectures {selectedChapter ? `• ${selectedChapter.title}` : ""}
                </h3>
                <p className="text-[11px] text-muted">Unlisted YouTube videos + PDF/DPP notes</p>
              </div>
              <Button
                size="sm"
                variant="primary"
                disabled={!selectedChapter}
                onClick={() =>
                  setLectureDrawer({
                    title: "",
                    description: "",
                    teacherName: batch.teachers[0]?.name || "DevSam Faculty",
                    orderIndex: lectures.length + 1,
                    durationSeconds: 1800,
                    youtubeUrl: "",
                    youtubeId: "",
                    isFreePreview: false,
                    isLive: false,
                    attachments: [],
                  })
                }
              >
                <Plus className="w-3.5 h-3.5" /> Add Lecture
              </Button>
            </div>
            <div className="p-3 space-y-2.5 max-h-[560px] overflow-y-auto">
              {!selectedChapter ? (
                <p className="text-xs text-muted text-center py-8">Select a chapter to manage lectures.</p>
              ) : loadingLectures ? (
                <SkeletonRows count={3} />
              ) : lectures.length === 0 ? (
                <p className="text-xs text-muted text-center py-8 px-3">
                  No lectures in this chapter yet. Add an unlisted YouTube video with PDFs.
                </p>
              ) : (
                lectures.map((lec) => {
                  const yt = extractYoutubeVideoId(lec.youtubeId, lec.youtubeUrl);
                  return (
                    <div
                      key={lec.id}
                      className="flex items-start gap-3 p-3 rounded-input border border-border bg-canvas"
                    >
                      <div className="w-24 aspect-video rounded-lg overflow-hidden bg-well border border-border shrink-0 relative">
                        {yt ? (
                          <img
                            src={lec.thumbnailUrl || youtubeThumbnail(yt)}
                            alt={lec.title}
                            className="w-full h-full object-cover"
                          />
                        ) : (
                          <div className="w-full h-full flex items-center justify-center text-muted">
                            <Play className="w-4 h-4" />
                          </div>
                        )}
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center gap-1.5 mb-0.5">
                          <Badge tone="neutral">#{lec.orderIndex}</Badge>
                          {lec.isFreePreview && <Badge tone="success">Free Demo</Badge>}
                          <span className="text-[11px] font-bold text-muted">
                            {formatDuration(lec.durationSeconds)}
                          </span>
                        </div>
                        <p className="text-sm font-bold text-ink line-clamp-2">{lec.title}</p>
                        <p className="text-[11px] text-muted mt-0.5">
                          {lec.teacherName} • {lec.attachments?.length || 0} PDF/DPP
                        </p>
                        <div className="flex items-center gap-2 mt-2">
                          <Button size="sm" variant="secondary" onClick={() => setLectureDrawer(lec)}>
                            <Edit3 className="w-3 h-3" /> Edit
                          </Button>
                          <Button
                            size="sm"
                            variant="danger"
                            onClick={() =>
                              setPendingDelete({
                                label: `lecture "${lec.title}"`,
                                run: async () => {
                                  if (!selectedSubject || !selectedChapter) return;
                                  await deleteDoc(
                                    doc(
                                      requireDb(),
                                      "batches",
                                      batch.id,
                                      "subjects",
                                      selectedSubject.id,
                                      "chapters",
                                      selectedChapter.id,
                                      "lectures",
                                      lec.id
                                    )
                                  );
                                  await recomputeCounts(selectedSubject.id, selectedChapter.id);
                                  toast("Lecture deleted");
                                  await loadSubjects();
                                  await loadChapters(selectedSubject.id);
                                  await loadLectures(selectedSubject.id, selectedChapter.id);
                                },
                              })
                            }
                          >
                            <Trash2 className="w-3 h-3" />
                          </Button>
                        </div>
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </Card>
        </div>
      )}

      {/* TAB 2: LIVE CLASSES */}
      {tab === "live" && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-lg font-extrabold text-ink">Unlisted YouTube Live Classes</h2>
              <p className="text-xs text-muted">Switch a session to LIVE to highlight it instantly on student Home screens.</p>
            </div>
            <Button
              variant="primary"
              onClick={() =>
                setLiveDrawer({
                  title: "",
                  subjectName: subjects[0]?.title || "",
                  teacherName: batch.teachers[0]?.name || "DevSam Faculty",
                  youtubeUrl: "",
                  youtubeId: "",
                  status: "UPCOMING",
                  scheduledStartMillis: Date.now() + 3600_000,
                  isChatEnabled: true,
                })
              }
            >
              <Plus className="w-4 h-4" /> Schedule Live Class
            </Button>
          </div>

          {loadingLive ? (
            <SkeletonRows count={3} />
          ) : liveSessions.length === 0 ? (
            <EmptyState
              icon={<Play className="w-6 h-6" />}
              title="No live sessions scheduled"
              description="Create an upcoming or LIVE unlisted YouTube class for this batch."
            />
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {liveSessions.map((s) => (
                <Card key={s.id} className="flex flex-col gap-3">
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <Badge
                        tone={s.status === "LIVE" ? "danger" : s.status === "UPCOMING" ? "warning" : "neutral"}
                      >
                        {s.status === "LIVE" ? "● LIVE NOW" : s.status}
                      </Badge>
                      <span className="text-xs font-bold text-muted">{s.subjectName}</span>
                    </div>
                    <div className="flex items-center gap-1">
                      <button
                        onClick={() => setLiveDrawer(s)}
                        className="p-1.5 rounded-lg text-muted hover:text-ink hover:bg-well"
                      >
                        <Edit3 className="w-4 h-4" />
                      </button>
                      <button
                        onClick={() =>
                          setPendingDelete({
                            label: `live session "${s.title}"`,
                            run: async () => {
                              await deleteDoc(doc(requireDb(), "batches", batch.id, "live_sessions", s.id));
                              toast("Live session deleted");
                              await loadLiveSessions();
                            },
                          })
                        }
                        className="p-1.5 rounded-lg text-muted hover:text-danger hover:bg-danger-soft"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                  <div>
                    <p className="text-base font-extrabold text-ink">{s.title}</p>
                    <p className="text-xs text-muted mt-0.5">
                      {s.teacherName} • {formatIstDateTime(s.scheduledStartMillis)}
                    </p>
                  </div>
                  <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-border">
                    {(["UPCOMING", "LIVE", "ENDED"] as const).map((st) => (
                      <Button
                        key={st}
                        size="sm"
                        variant={s.status === st ? (st === "LIVE" ? "danger" : "dark") : "secondary"}
                        onClick={() => quickSetLiveStatus(s, st)}
                      >
                        {st === "LIVE" ? "Go Live" : st === "ENDED" ? "End Session" : "Upcoming"}
                      </Button>
                    ))}
                  </div>
                </Card>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 3: MCQ TESTS */}
      {tab === "tests" && <McqTestsManager batch={batch} subjects={subjects} />}

      {/* TAB 4: LEGACY batch_chapters */}
      {tab === "legacy" && <LegacyChaptersTab batch={batch} onMigrated={loadSubjects} />}

      {/* Subject Drawer */}
      <Drawer
        open={Boolean(subjectDrawer)}
        onClose={() => setSubjectDrawer(null)}
        title={subjectDrawer?.id ? "Edit Subject" : "Add Subject"}
        width="md"
        footer={
          <>
            <Button variant="secondary" onClick={() => setSubjectDrawer(null)}>Cancel</Button>
            <Button variant="primary" loading={saving} onClick={saveSubject}>Save Subject</Button>
          </>
        }
      >
        {subjectDrawer && (
          <div className="space-y-4">
            <Field label="Subject Title" required>
              <Input
                value={subjectDrawer.title || ""}
                onChange={(e) => setSubjectDrawer({ ...subjectDrawer, title: e.target.value })}
                placeholder="e.g., History, Physics, Hindi (100 Marks)"
              />
            </Field>
            <div className="grid grid-cols-2 gap-3">
              <Field label="Icon Key">
                <Select
                  value={subjectDrawer.iconKey || "books"}
                  onChange={(e) => setSubjectDrawer({ ...subjectDrawer, iconKey: e.target.value })}
                >
                  {["books", "history", "geography", "polity", "economics", "hindi", "english", "physics", "chemistry", "maths", "biology", "notices"].map((k) => (
                    <option key={k} value={k}>{k}</option>
                  ))}
                </Select>
              </Field>
              <Field label="Order Index">
                <Input
                  type="number"
                  value={subjectDrawer.orderIndex ?? 1}
                  onChange={(e) => setSubjectDrawer({ ...subjectDrawer, orderIndex: Number(e.target.value) })}
                />
              </Field>
            </div>
          </div>
        )}
      </Drawer>

      {/* Chapter Drawer */}
      <Drawer
        open={Boolean(chapterDrawer)}
        onClose={() => setChapterDrawer(null)}
        title={chapterDrawer?.id ? "Edit Chapter" : "Add Chapter"}
        width="md"
        footer={
          <>
            <Button variant="secondary" onClick={() => setChapterDrawer(null)}>Cancel</Button>
            <Button variant="primary" loading={saving} onClick={saveChapter}>Save Chapter</Button>
          </>
        }
      >
        {chapterDrawer && (
          <div className="space-y-4">
            <Field label="Chapter Title" required>
              <Input
                value={chapterDrawer.title || ""}
                onChange={(e) => setChapterDrawer({ ...chapterDrawer, title: e.target.value })}
                placeholder="e.g., Ch 01 · Bricks, Beads & Bones"
              />
            </Field>
            <Field label="Order Index">
              <Input
                type="number"
                value={chapterDrawer.orderIndex ?? 1}
                onChange={(e) => setChapterDrawer({ ...chapterDrawer, orderIndex: Number(e.target.value) })}
              />
            </Field>
            <Switch
              checked={Boolean(chapterDrawer.isNew)}
              onChange={(checked) => setChapterDrawer({ ...chapterDrawer, isNew: checked })}
              label="Mark as NEW Chapter"
              description="Triggers New Chapter Alert on student Home & Announcements screen."
            />
          </div>
        )}
      </Drawer>

      {/* Lecture Drawer */}
      <Drawer
        open={Boolean(lectureDrawer)}
        onClose={() => setLectureDrawer(null)}
        title={lectureDrawer?.id ? "Edit Lecture" : "Add Unlisted YouTube Lecture"}
        width="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setLectureDrawer(null)}>Cancel</Button>
            <Button variant="primary" loading={saving} onClick={saveLecture}>Save Lecture</Button>
          </>
        }
      >
        {lectureDrawer && (
          <div className="space-y-4">
            <Field label="Lecture Title" required>
              <Input
                value={lectureDrawer.title || ""}
                onChange={(e) => setLectureDrawer({ ...lectureDrawer, title: e.target.value })}
                placeholder="L-01: Harappan Town Planning & Major Sites"
              />
            </Field>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <Field label="Unlisted YouTube URL or 11-char ID" hint="Supports watch?v=, youtu.be/, /live/, /embed/">
                <Input
                  value={lectureDrawer.youtubeUrl || lectureDrawer.youtubeId || ""}
                  onChange={(e) => {
                    const val = e.target.value;
                    setLectureDrawer({
                      ...lectureDrawer,
                      youtubeUrl: val,
                      youtubeId: extractYoutubeVideoId("", val),
                    });
                  }}
                  placeholder="https://youtu.be/M7lc1UVf-VE"
                />
              </Field>
              <Field label="Teacher Name">
                <Input
                  value={lectureDrawer.teacherName || ""}
                  onChange={(e) => setLectureDrawer({ ...lectureDrawer, teacherName: e.target.value })}
                />
              </Field>
            </div>

            {liveLecturePreviewYt && (
              <div className="flex items-center gap-3 p-3 rounded-input bg-well border border-border">
                <img
                  src={youtubeThumbnail(liveLecturePreviewYt)}
                  alt="YouTube preview"
                  className="w-28 aspect-video rounded-lg object-cover border border-border"
                />
                <div>
                  <Badge tone="success">Valid YouTube ID</Badge>
                  <p className="text-xs font-mono font-bold text-ink mt-1">{liveLecturePreviewYt}</p>
                </div>
              </div>
            )}

            <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
              <Field label="Duration (seconds)">
                <Input
                  type="number"
                  value={lectureDrawer.durationSeconds ?? 0}
                  onChange={(e) => setLectureDrawer({ ...lectureDrawer, durationSeconds: Number(e.target.value) })}
                />
              </Field>
              <Field label="Order Index">
                <Input
                  type="number"
                  value={lectureDrawer.orderIndex ?? 1}
                  onChange={(e) => setLectureDrawer({ ...lectureDrawer, orderIndex: Number(e.target.value) })}
                />
              </Field>
              <div className="flex items-end pb-2">
                <Switch
                  checked={Boolean(lectureDrawer.isFreePreview)}
                  onChange={(v) => setLectureDrawer({ ...lectureDrawer, isFreePreview: v })}
                  label="Free Preview"
                />
              </div>
            </div>

            <Field label="Description">
              <Textarea
                value={lectureDrawer.description || ""}
                onChange={(e) => setLectureDrawer({ ...lectureDrawer, description: e.target.value })}
                placeholder="Topics covered, PYQs discussed, homework notes…"
              />
            </Field>

            {/* Attachments Editor */}
            <div className="border-t border-border pt-4 space-y-3">
              <div className="flex items-center justify-between">
                <h4 className="text-sm font-extrabold text-ink">PDF Notes & DPP Attachments</h4>
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() =>
                    setLectureDrawer({
                      ...lectureDrawer,
                      attachments: [
                        ...(lectureDrawer.attachments || []),
                        { title: "", type: "PDF", url: "", sizeLabel: "1.2 MB" },
                      ],
                    })
                  }
                >
                  <Plus className="w-3.5 h-3.5" /> Add File
                </Button>
              </div>
              {(lectureDrawer.attachments || []).map((att, idx) => (
                <div key={idx} className="grid grid-cols-1 sm:grid-cols-12 gap-2 p-3 rounded-input bg-canvas border border-border">
                  <Input
                    className="sm:col-span-4"
                    placeholder="Notes title"
                    value={att.title}
                    onChange={(e) => {
                      const next = [...(lectureDrawer.attachments || [])];
                      next[idx] = { ...att, title: e.target.value };
                      setLectureDrawer({ ...lectureDrawer, attachments: next });
                    }}
                  />
                  <Select
                    className="sm:col-span-2"
                    value={att.type}
                    onChange={(e) => {
                      const next = [...(lectureDrawer.attachments || [])];
                      next[idx] = { ...att, type: e.target.value };
                      setLectureDrawer({ ...lectureDrawer, attachments: next });
                    }}
                  >
                    <option value="PDF">PDF</option>
                    <option value="DPP">DPP</option>
                    <option value="SLIDES">SLIDES</option>
                  </Select>
                  <Input
                    className="sm:col-span-4"
                    placeholder="https://.../notes.pdf"
                    value={att.url}
                    onChange={(e) => {
                      const next = [...(lectureDrawer.attachments || [])];
                      next[idx] = { ...att, url: e.target.value };
                      setLectureDrawer({ ...lectureDrawer, attachments: next });
                    }}
                  />
                  <div className="sm:col-span-2 flex items-center gap-1">
                    <Input
                      placeholder="Size"
                      value={att.sizeLabel}
                      onChange={(e) => {
                        const next = [...(lectureDrawer.attachments || [])];
                        next[idx] = { ...att, sizeLabel: e.target.value };
                        setLectureDrawer({ ...lectureDrawer, attachments: next });
                      }}
                    />
                    <button
                      onClick={() => {
                        const next = (lectureDrawer.attachments || []).filter((_, i) => i !== idx);
                        setLectureDrawer({ ...lectureDrawer, attachments: next });
                      }}
                      className="p-2 text-muted hover:text-danger"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </Drawer>

      {/* Live Session Drawer */}
      <Drawer
        open={Boolean(liveDrawer)}
        onClose={() => setLiveDrawer(null)}
        title={liveDrawer?.id ? "Edit Live Session" : "Schedule Live Class"}
        width="md"
        footer={
          <>
            <Button variant="secondary" onClick={() => setLiveDrawer(null)}>Cancel</Button>
            <Button variant="primary" loading={saving} onClick={saveLiveSession}>Save Session</Button>
          </>
        }
      >
        {liveDrawer && (
          <div className="space-y-4">
            <Field label="Session Title" required>
              <Input
                value={liveDrawer.title || ""}
                onChange={(e) => setLiveDrawer({ ...liveDrawer, title: e.target.value })}
                placeholder="Live Doubt Marathon: Harappan Civilization"
              />
            </Field>
            <div className="grid grid-cols-2 gap-3">
              <Field label="Subject">
                <Input
                  value={liveDrawer.subjectName || ""}
                  onChange={(e) => setLiveDrawer({ ...liveDrawer, subjectName: e.target.value })}
                />
              </Field>
              <Field label="Teacher">
                <Input
                  value={liveDrawer.teacherName || ""}
                  onChange={(e) => setLiveDrawer({ ...liveDrawer, teacherName: e.target.value })}
                />
              </Field>
            </div>
            <Field label="Unlisted YouTube Live URL / ID">
              <Input
                value={liveDrawer.youtubeUrl || liveDrawer.youtubeId || ""}
                onChange={(e) => {
                  const val = e.target.value;
                  setLiveDrawer({
                    ...liveDrawer,
                    youtubeUrl: val,
                    youtubeId: extractYoutubeVideoId("", val),
                  });
                }}
              />
            </Field>
            {liveSessionPreviewYt && (
              <img
                src={youtubeThumbnail(liveSessionPreviewYt)}
                alt="Live thumbnail preview"
                className="w-40 aspect-video rounded-lg object-cover border border-border"
              />
            )}
            <div className="grid grid-cols-2 gap-3">
              <Field label="Status">
                <Select
                  value={liveDrawer.status || "UPCOMING"}
                  onChange={(e) =>
                    setLiveDrawer({ ...liveDrawer, status: e.target.value as LiveSessionNode["status"] })
                  }
                >
                  <option value="UPCOMING">UPCOMING</option>
                  <option value="LIVE">LIVE</option>
                  <option value="ENDED">ENDED</option>
                </Select>
              </Field>
              <Field label="Start Date & Time (IST)">
                <Input
                  type="datetime-local"
                  value={millisToDateTimeLocal(Number(liveDrawer.scheduledStartMillis) || Date.now())}
                  onChange={(e) =>
                    setLiveDrawer({ ...liveDrawer, scheduledStartMillis: dateTimeLocalToMillis(e.target.value) })
                  }
                />
              </Field>
            </div>
            <Switch
              checked={liveDrawer.isChatEnabled !== false}
              onChange={(v) => setLiveDrawer({ ...liveDrawer, isChatEnabled: v })}
              label="Enable Live Chat"
              description="Auto-cleared after session ends per Redis blueprint."
            />
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={Boolean(pendingDelete)}
        title="Confirm Deletion"
        description={`Delete ${pendingDelete?.label || "this item"}? This cannot be undone.`}
        confirmLabel="Delete"
        onCancel={() => setPendingDelete(null)}
        onConfirm={async () => {
          if (!pendingDelete) return;
          try {
            await pendingDelete.run();
          } catch (e) {
            toast(e instanceof Error ? e.message : "Delete failed", "error");
          } finally {
            setPendingDelete(null);
          }
        }}
      />
    </div>
  );
};
