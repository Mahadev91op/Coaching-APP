import React, { useMemo, useState } from "react";
import { Plus, Search, Edit3, Trash2, FolderTree, Layers, X } from "lucide-react";
import { deleteDoc, doc, setDoc } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import type { BatchDemoVideo, BatchFaq, BatchItem, BatchTeacher } from "../lib/types";
import { extractYoutubeVideoId, formatInr, isSafeHttpUrl, slugifyId, youtubeThumbnail } from "../lib/utils";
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
  SectionHeader,
  Select,
  SkeletonRows,
  Switch,
  Textarea,
} from "../components/ui";
import { BatchClassroomManager } from "./BatchClassroomManager";

const EMPTY_BATCH: BatchItem = {
  id: "",
  title: "",
  subtitle: "",
  classTag: "Class 12",
  medium: "Hindi",
  board: "Bihar Board",
  goalTags: [],
  startDateLabel: "",
  statusLabel: "Ongoing",
  durationLabel: "",
  validityLabel: "Till Exam 2027",
  supportContact: "",
  subjectsSummary: "",
  bannerUrl: "",
  bannerKey: "arts_boards",
  accentToken: "lavender",
  termsSummary: "",
  mrpInr: 999,
  salePriceInr: 299,
  offerBannerText: "",
  highlights: [],
  demoVideos: [],
  teachers: [],
  tests: [],
  otherDetails: [],
  faqs: [],
  isEnabled: true,
};

export const BatchesPage: React.FC<{
  batches: BatchItem[];
  loading: boolean;
  onRefresh: () => Promise<void>;
}> = ({ batches, loading, onRefresh }) => {
  const { toast } = useAdmin();
  const [search, setSearch] = useState("");
  const [classroomBatch, setClassroomBatch] = useState<BatchItem | null>(null);
  const [draft, setDraft] = useState<BatchItem | null>(null);
  const [goalTagsText, setGoalTagsText] = useState("");
  const [highlightsText, setHighlightsText] = useState("");
  const [drawerTab, setDrawerTab] = useState<"basic" | "media" | "people" | "faq">("basic");
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<BatchItem | null>(null);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return batches;
    return batches.filter((b) =>
      `${b.title} ${b.classTag} ${b.board} ${b.medium} ${b.id}`.toLowerCase().includes(q)
    );
  }, [batches, search]);

  if (classroomBatch) {
    return (
      <BatchClassroomManager
        batch={classroomBatch}
        onBack={() => {
          setClassroomBatch(null);
          onRefresh();
        }}
      />
    );
  }

  const openEditor = (b: BatchItem) => {
    setDraft({ ...b });
    setGoalTagsText((b.goalTags || []).join(", "));
    setHighlightsText((b.highlights || []).join("\n"));
    setDrawerTab("basic");
  };

  const saveBatch = async () => {
    if (!draft?.title.trim()) return toast("Batch title is required.", "error");
    if (draft.bannerUrl && !isSafeHttpUrl(draft.bannerUrl)) {
      return toast("Banner URL must start with http:// or https://", "error");
    }
    setSaving(true);
    try {
      const id = draft.id.trim() || slugifyId(draft.title, "batch");
      const payload = {
        title: draft.title.trim(),
        subtitle: draft.subtitle.trim(),
        classTag: draft.classTag.trim(),
        medium: draft.medium.trim(),
        board: draft.board.trim(),
        goalTags: goalTagsText
          .split(",")
          .map((t) => t.trim())
          .filter(Boolean),
        startDateLabel: draft.startDateLabel.trim(),
        statusLabel: draft.statusLabel.trim(),
        durationLabel: draft.durationLabel.trim(),
        validityLabel: draft.validityLabel.trim(),
        supportContact: draft.supportContact.trim(),
        subjectsSummary: draft.subjectsSummary.trim(),
        bannerUrl: draft.bannerUrl.trim(),
        bannerKey: draft.bannerKey.trim(),
        accentToken: draft.accentToken.trim(),
        termsSummary: draft.termsSummary.trim(),
        mrpInr: Math.max(0, Number(draft.mrpInr) || 0),
        salePriceInr: Math.max(0, Number(draft.salePriceInr) || 0),
        offerBannerText: draft.offerBannerText.trim(),
        highlights: highlightsText
          .split("\n")
          .map((h) => h.trim())
          .filter(Boolean),
        demoVideos: (draft.demoVideos || []).map((v) => {
          const ytId = extractYoutubeVideoId(v.youtubeId, v.youtubeUrl);
          return { ...v, youtubeId: ytId, thumbnailUrl: v.thumbnailUrl || youtubeThumbnail(ytId) };
        }),
        teachers: (draft.teachers || []).filter((t) => t.name.trim()),
        tests: draft.tests || [],
        otherDetails: (draft.otherDetails || []).filter((d) => d.label.trim()),
        faqs: (draft.faqs || []).filter((f) => f.question.trim()),
        isEnabled: Boolean(draft.isEnabled),
      };
      await setDoc(doc(requireDb(), "batches", id), payload);
      toast(draft.id ? "Batch updated!" : "Batch created!");
      setDraft(null);
      await onRefresh();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Save failed", "error");
    } finally {
      setSaving(false);
    }
  };

  const toggleEnabled = async (b: BatchItem) => {
    const currentlyEnabled = b.isEnabled !== false;
    try {
      await setDoc(doc(requireDb(), "batches", b.id), { isEnabled: !currentlyEnabled }, { merge: true });
      toast(!currentlyEnabled ? "Batch published!" : "Batch hidden from app");
      await onRefresh();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Toggle failed", "error");
    }
  };

  return (
    <div className="space-y-5 animate-fade-up">
      <SectionHeader
        title="Batches & Classroom CMS"
        subtitle="Edit every batch detail, price, teacher, FAQ, or drill into Syllabus Tree, Live Classes, and MCQ Tests."
        action={
          <Button variant="primary" onClick={() => openEditor(EMPTY_BATCH)}>
            <Plus className="w-4 h-4" /> New Batch
          </Button>
        }
      />

      <div className="relative max-w-md">
        <Search className="w-4 h-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
        <Input
          className="pl-9"
          placeholder="Search batches by title, board, class, ID…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {loading ? (
        <SkeletonRows count={4} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Layers className="w-6 h-6" />}
          title="No batches found"
          description="Create your first coaching batch to start adding subjects, chapters, lectures, and MCQ tests."
          action={
            <Button variant="primary" onClick={() => openEditor(EMPTY_BATCH)}>
              <Plus className="w-4 h-4" /> Create Batch
            </Button>
          }
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {filtered.map((b) => {
            const discount =
              b.mrpInr > 0 && b.salePriceInr < b.mrpInr
                ? Math.round(((b.mrpInr - b.salePriceInr) / b.mrpInr) * 100)
                : 0;
            return (
              <Card key={b.id} className="flex flex-col gap-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-1.5">
                    <Badge tone={b.isEnabled !== false ? "success" : "neutral"}>
                      {b.isEnabled !== false ? "Active" : "Hidden"}
                    </Badge>
                    <Badge tone="brand">{b.medium}</Badge>
                    {discount > 0 && <Badge tone="warning">{discount}% OFF</Badge>}
                  </div>
                  <Switch checked={b.isEnabled !== false} onChange={() => toggleEnabled(b)} />
                </div>

                {b.bannerUrl && isSafeHttpUrl(b.bannerUrl) && (
                  <img
                    src={b.bannerUrl}
                    alt={b.title}
                    className="w-full aspect-video rounded-input object-cover border border-border"
                  />
                )}

                <div className="min-w-0 flex-1">
                  <h3 className="text-base font-extrabold text-ink line-clamp-2">{b.title}</h3>
                  <p className="text-xs text-muted mt-0.5 truncate">
                    {b.classTag} • {b.board} • {b.statusLabel}
                  </p>
                  <div className="flex items-baseline gap-2 mt-2">
                    <span className="text-lg font-extrabold text-ink tabular-nums">
                      {b.salePriceInr > 0 ? formatInr(b.salePriceInr) : "Free"}
                    </span>
                    {b.mrpInr > b.salePriceInr && (
                      <span className="text-xs text-muted line-through tabular-nums">
                        {formatInr(b.mrpInr)}
                      </span>
                    )}
                  </div>
                </div>

                <div className="flex items-center gap-2 pt-3 border-t border-border">
                  <Button
                    variant="dark"
                    size="sm"
                    className="flex-1"
                    onClick={() => setClassroomBatch(b)}
                  >
                    <FolderTree className="w-3.5 h-3.5" /> Classroom
                  </Button>
                  <Button variant="secondary" size="sm" onClick={() => openEditor(b)}>
                    <Edit3 className="w-3.5 h-3.5" /> Edit
                  </Button>
                  <Button variant="danger" size="sm" onClick={() => setDeleteTarget(b)}>
                    <Trash2 className="w-3.5 h-3.5" />
                  </Button>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      {/* Batch Full Editor Drawer */}
      <Drawer
        open={Boolean(draft)}
        onClose={() => setDraft(null)}
        title={draft?.id ? `Edit Batch: ${draft.title}` : "Create New Batch"}
        subtitle="Changes sync directly to the DevSam Academy Android app."
        width="xl"
        footer={
          <>
            <Button variant="secondary" onClick={() => setDraft(null)}>Cancel</Button>
            <Button variant="primary" loading={saving} onClick={saveBatch}>Save Batch</Button>
          </>
        }
      >
        {draft && (
          <div className="space-y-5">
            <div className="flex items-center gap-1 p-1 rounded-input bg-well border border-border-strong w-fit">
              {(
                [
                  ["basic", "Details & Price"],
                  ["media", "Demo Videos"],
                  ["people", "Teachers"],
                  ["faq", "FAQs & Extra"],
                ] as const
              ).map(([k, lbl]) => (
                <button
                  key={k}
                  onClick={() => setDrawerTab(k)}
                  className={`px-3 h-8 rounded-lg text-xs font-extrabold ${
                    drawerTab === k ? "bg-card text-ink border border-border" : "text-muted hover:text-ink"
                  }`}
                >
                  {lbl}
                </button>
              ))}
            </div>

            {drawerTab === "basic" && (
              <div className="space-y-4">
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <Field label="Batch Document ID" hint="Leave blank to auto-generate">
                    <Input
                      value={draft.id}
                      disabled={batches.some((b) => b.id === draft.id && draft.id !== "")}
                      onChange={(e) => setDraft({ ...draft, id: e.target.value })}
                      placeholder="jeet_bihar_12_arts"
                    />
                  </Field>
                  <Field label="Status Label">
                    <Input
                      value={draft.statusLabel}
                      onChange={(e) => setDraft({ ...draft, statusLabel: e.target.value })}
                    />
                  </Field>
                </div>
                <Field label="Title" required>
                  <Input
                    value={draft.title}
                    onChange={(e) => setDraft({ ...draft, title: e.target.value })}
                  />
                </Field>
                <Field label="Subtitle">
                  <Input
                    value={draft.subtitle}
                    onChange={(e) => setDraft({ ...draft, subtitle: e.target.value })}
                  />
                </Field>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  <Field label="Class Tag">
                    <Input value={draft.classTag} onChange={(e) => setDraft({ ...draft, classTag: e.target.value })} />
                  </Field>
                  <Field label="Board / Exam">
                    <Input value={draft.board} onChange={(e) => setDraft({ ...draft, board: e.target.value })} />
                  </Field>
                  <Field label="Medium">
                    <Select value={draft.medium} onChange={(e) => setDraft({ ...draft, medium: e.target.value })}>
                      <option value="Hindi">Hindi</option>
                      <option value="English">English</option>
                      <option value="Hinglish">Hinglish</option>
                      <option value="Bengali">Bengali</option>
                    </Select>
                  </Field>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                  <Field label="MRP (₹)">
                    <Input
                      type="number"
                      value={draft.mrpInr}
                      onChange={(e) => setDraft({ ...draft, mrpInr: Number(e.target.value) })}
                    />
                  </Field>
                  <Field label="Sale Price (₹)">
                    <Input
                      type="number"
                      value={draft.salePriceInr}
                      onChange={(e) => setDraft({ ...draft, salePriceInr: Number(e.target.value) })}
                    />
                  </Field>
                  <Field label="Start Date">
                    <Input
                      value={draft.startDateLabel}
                      onChange={(e) => setDraft({ ...draft, startDateLabel: e.target.value })}
                    />
                  </Field>
                  <Field label="Validity">
                    <Input
                      value={draft.validityLabel}
                      onChange={(e) => setDraft({ ...draft, validityLabel: e.target.value })}
                    />
                  </Field>
                </div>
                <Field label="Banner Image URL">
                  <Input
                    value={draft.bannerUrl}
                    onChange={(e) => setDraft({ ...draft, bannerUrl: e.target.value })}
                    placeholder="https://..."
                  />
                </Field>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <Field label="Goal Match Tags (comma separated)" hint="e.g., 12th, arts, bihar">
                    <Input value={goalTagsText} onChange={(e) => setGoalTagsText(e.target.value)} />
                  </Field>
                  <Field label="Offer Banner Text">
                    <Input
                      value={draft.offerBannerText}
                      onChange={(e) => setDraft({ ...draft, offerBannerText: e.target.value })}
                    />
                  </Field>
                </div>
                <Field label="Subjects Summary">
                  <Input
                    value={draft.subjectsSummary}
                    onChange={(e) => setDraft({ ...draft, subjectsSummary: e.target.value })}
                    placeholder="History, Geography, Polity, Hindi, English"
                  />
                </Field>
                <Field label="Highlights (one per line)">
                  <Textarea value={highlightsText} onChange={(e) => setHighlightsText(e.target.value)} />
                </Field>
                <Switch
                  checked={draft.isEnabled}
                  onChange={(v) => setDraft({ ...draft, isEnabled: v })}
                  label="Batch Published (Visible to Students)"
                />
              </div>
            )}

            {drawerTab === "media" && (
              <div className="space-y-3">
                <div className="flex justify-between items-center">
                  <p className="text-sm font-bold text-ink">Free Demo Videos ({draft.demoVideos.length})</p>
                  <Button
                    size="sm"
                    variant="secondary"
                    onClick={() =>
                      setDraft({
                        ...draft,
                        demoVideos: [
                          ...draft.demoVideos,
                          {
                            id: `demo_${Date.now().toString(36)}`,
                            title: "",
                            subject: "",
                            durationLabel: "25 min",
                            youtubeUrl: "",
                            youtubeId: "",
                            thumbnailUrl: "",
                            channelName: "DevSam Academy",
                            description: "",
                            attachments: [],
                          } as BatchDemoVideo,
                        ],
                      })
                    }
                  >
                    <Plus className="w-3.5 h-3.5" /> Add Demo Video
                  </Button>
                </div>
                {draft.demoVideos.map((v, i) => (
                  <Card key={v.id || i} className="space-y-3 bg-canvas">
                    <div className="flex justify-between items-center">
                      <Badge tone="brand">Demo #{i + 1}</Badge>
                      <button
                        onClick={() =>
                          setDraft({ ...draft, demoVideos: draft.demoVideos.filter((_, idx) => idx !== i) })
                        }
                        className="text-muted hover:text-danger"
                      >
                        <X className="w-4 h-4" />
                      </button>
                    </div>
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                      <Input
                        placeholder="Title"
                        value={v.title}
                        onChange={(e) => {
                          const next = [...draft.demoVideos];
                          next[i] = { ...v, title: e.target.value };
                          setDraft({ ...draft, demoVideos: next });
                        }}
                      />
                      <Input
                        placeholder="Subject"
                        value={v.subject}
                        onChange={(e) => {
                          const next = [...draft.demoVideos];
                          next[i] = { ...v, subject: e.target.value };
                          setDraft({ ...draft, demoVideos: next });
                        }}
                      />
                      <Input
                        placeholder="YouTube URL or ID"
                        value={v.youtubeUrl || v.youtubeId}
                        onChange={(e) => {
                          const next = [...draft.demoVideos];
                          next[i] = {
                            ...v,
                            youtubeUrl: e.target.value,
                            youtubeId: extractYoutubeVideoId("", e.target.value),
                          };
                          setDraft({ ...draft, demoVideos: next });
                        }}
                      />
                      <Input
                        placeholder="Duration label (e.g., 32 min)"
                        value={v.durationLabel}
                        onChange={(e) => {
                          const next = [...draft.demoVideos];
                          next[i] = { ...v, durationLabel: e.target.value };
                          setDraft({ ...draft, demoVideos: next });
                        }}
                      />
                    </div>
                  </Card>
                ))}
              </div>
            )}

            {drawerTab === "people" && (
              <div className="space-y-3">
                <div className="flex justify-between items-center">
                  <p className="text-sm font-bold text-ink">Faculty / Teachers ({draft.teachers.length})</p>
                  <Button
                    size="sm"
                    variant="secondary"
                    onClick={() =>
                      setDraft({
                        ...draft,
                        teachers: [
                          ...draft.teachers,
                          {
                            id: `t_${Date.now().toString(36)}`,
                            name: "",
                            subject: "",
                            experienceLabel: "5+ Yrs",
                            initials: "DS",
                          } as BatchTeacher,
                        ],
                      })
                    }
                  >
                    <Plus className="w-3.5 h-3.5" /> Add Teacher
                  </Button>
                </div>
                {draft.teachers.map((t, i) => (
                  <div key={t.id || i} className="grid grid-cols-12 gap-2 p-3 rounded-input bg-canvas border border-border">
                    <Input
                      className="col-span-4"
                      placeholder="Name"
                      value={t.name}
                      onChange={(e) => {
                        const next = [...draft.teachers];
                        next[i] = { ...t, name: e.target.value };
                        setDraft({ ...draft, teachers: next });
                      }}
                    />
                    <Input
                      className="col-span-3"
                      placeholder="Subject"
                      value={t.subject}
                      onChange={(e) => {
                        const next = [...draft.teachers];
                        next[i] = { ...t, subject: e.target.value };
                        setDraft({ ...draft, teachers: next });
                      }}
                    />
                    <Input
                      className="col-span-3"
                      placeholder="Experience"
                      value={t.experienceLabel}
                      onChange={(e) => {
                        const next = [...draft.teachers];
                        next[i] = { ...t, experienceLabel: e.target.value };
                        setDraft({ ...draft, teachers: next });
                      }}
                    />
                    <Input
                      className="col-span-1"
                      placeholder="DS"
                      value={t.initials}
                      onChange={(e) => {
                        const next = [...draft.teachers];
                        next[i] = { ...t, initials: e.target.value.slice(0, 2).toUpperCase() };
                        setDraft({ ...draft, teachers: next });
                      }}
                    />
                    <button
                      onClick={() =>
                        setDraft({ ...draft, teachers: draft.teachers.filter((_, idx) => idx !== i) })
                      }
                      className="col-span-1 flex items-center justify-center text-muted hover:text-danger"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}

            {drawerTab === "faq" && (
              <div className="space-y-4">
                <div className="flex justify-between items-center">
                  <p className="text-sm font-bold text-ink">FAQs ({draft.faqs.length})</p>
                  <Button
                    size="sm"
                    variant="secondary"
                    onClick={() =>
                      setDraft({
                        ...draft,
                        faqs: [...draft.faqs, { question: "", answer: "" } as BatchFaq],
                      })
                    }
                  >
                    <Plus className="w-3.5 h-3.5" /> Add FAQ
                  </Button>
                </div>
                {draft.faqs.map((f, i) => (
                  <Card key={i} className="space-y-2 bg-canvas">
                    <div className="flex gap-2">
                      <Input
                        placeholder="Question"
                        value={f.question}
                        onChange={(e) => {
                          const next = [...draft.faqs];
                          next[i] = { ...f, question: e.target.value };
                          setDraft({ ...draft, faqs: next });
                        }}
                      />
                      <button
                        onClick={() => setDraft({ ...draft, faqs: draft.faqs.filter((_, idx) => idx !== i) })}
                        className="text-muted hover:text-danger px-2"
                      >
                        <X className="w-4 h-4" />
                      </button>
                    </div>
                    <Textarea
                      placeholder="Answer"
                      value={f.answer}
                      onChange={(e) => {
                        const next = [...draft.faqs];
                        next[i] = { ...f, answer: e.target.value };
                        setDraft({ ...draft, faqs: next });
                      }}
                    />
                  </Card>
                ))}
                <Field label="Terms / Refund Summary">
                  <Textarea
                    value={draft.termsSummary}
                    onChange={(e) => setDraft({ ...draft, termsSummary: e.target.value })}
                  />
                </Field>
              </div>
            )}
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Batch"
        description={`Delete "${deleteTarget?.title}"? Existing subcollections remain unless removed separately.`}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={async () => {
          if (!deleteTarget) return;
          try {
            await deleteDoc(doc(requireDb(), "batches", deleteTarget.id));
            toast("Batch deleted");
            await onRefresh();
          } catch (e) {
            toast(e instanceof Error ? e.message : "Delete failed", "error");
          } finally {
            setDeleteTarget(null);
          }
        }}
      />
    </div>
  );
};
