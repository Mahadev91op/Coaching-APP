"use client";

import React, { useCallback, useEffect, useState } from "react";
import {
  Plus,
  Edit3,
  Trash2,
  FolderOutput,
  Archive,
  X,
  ExternalLink,
  Lock,
  Unlock,
} from "lucide-react";
import {
  collection,
  deleteDoc,
  doc,
  getDocs,
  query,
  setDoc,
  where,
  writeBatch,
} from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import type {
  BatchItem,
  LegacyBatchChapterItem,
  LegacyBatchSubjectFolder,
} from "../lib/types";
import { isSafeHttpUrl, slugifyId } from "../lib/utils";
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
} from "../components/ui";

const ICON_KEYS = [
  "notices",
  "books",
  "history",
  "geography",
  "polity",
  "economics",
  "hindi",
  "english",
  "physics",
  "chemistry",
  "maths",
  "biology",
];

export const LegacyChaptersTab: React.FC<{
  batch: BatchItem;
  onMigrated: () => Promise<void>;
}> = ({ batch, onMigrated }) => {
  const { toast } = useAdmin();
  const [folders, setFolders] = useState<LegacyBatchSubjectFolder[]>([]);
  const [loading, setLoading] = useState(true);
  const [drawer, setDrawer] = useState<Partial<LegacyBatchSubjectFolder> | null>(null);
  const [saving, setSaving] = useState(false);
  const [migratingId, setMigratingId] = useState<string | null>(null);
  const [pendingDelete, setPendingDelete] = useState<LegacyBatchSubjectFolder | null>(null);

  const loadLegacy = useCallback(async () => {
    setLoading(true);
    try {
      const snap = await getDocs(
        query(collection(requireDb(), "batch_chapters"), where("batchId", "==", batch.id))
      );
      const list = snap.docs.map((d) => {
        const data = d.data() as Partial<LegacyBatchSubjectFolder>;
        return {
          id: d.id,
          batchId: data.batchId || batch.id,
          subjectName: data.subjectName || d.id,
          iconKey: data.iconKey || "notices",
          chapterCount: Number(data.chapterCount ?? (data.chapters?.length || 0)),
          chapters: Array.isArray(data.chapters) ? data.chapters : [],
        };
      });
      list.sort((a, b) => (a.subjectName || "").localeCompare(b.subjectName || ""));
      setFolders(list);
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to load legacy batch_chapters", "error");
    } finally {
      setLoading(false);
    }
  }, [batch.id, toast]);

  useEffect(() => {
    void loadLegacy();
  }, [loadLegacy]);

  const handleSave = async () => {
    if (!drawer?.subjectName?.trim()) {
      toast("Subject name is required.", "error");
      return;
    }
    const cleanChapters: LegacyBatchChapterItem[] = (drawer.chapters || [])
      .filter((c) => c.title.trim())
      .map((c, idx) => ({
        id: c.id?.trim() || slugifyId(c.title, `ch_${idx + 1}`),
        title: c.title.trim(),
        subtitle: (c.subtitle || "").trim(),
        type: c.type || "PDF",
        durationOrPages: (c.durationOrPages || "").trim(),
        url: (c.url || "").trim(),
        isLocked: Boolean(c.isLocked),
      }));

    if (cleanChapters.some((c) => c.url && !isSafeHttpUrl(c.url))) {
      toast("All chapter URLs must start with http:// or https://", "error");
      return;
    }

    setSaving(true);
    try {
      const id = drawer.id || `${batch.id}_${slugifyId(drawer.subjectName, "folder")}`;
      await setDoc(doc(requireDb(), "batch_chapters", id), {
        batchId: batch.id,
        subjectName: drawer.subjectName.trim(),
        iconKey: (drawer.iconKey || "notices").trim(),
        chapterCount: cleanChapters.length,
        chapters: cleanChapters,
      });
      toast("Legacy folder saved!");
      setDrawer(null);
      await loadLegacy();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Failed to save legacy folder", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!pendingDelete) return;
    setSaving(true);
    try {
      await deleteDoc(doc(requireDb(), "batch_chapters", pendingDelete.id));
      toast(`Deleted legacy folder "${pendingDelete.subjectName}"`);
      setPendingDelete(null);
      await loadLegacy();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Delete failed", "error");
    } finally {
      setSaving(false);
    }
  };

  /**
   * One-click copy from flat legacy `batch_chapters/{docId}` into normalized
   * `batches/{batchId}/subjects/{slug}` + `chapters/{slug}` tree without deleting legacy data.
   */
  const handleCopyToNewTree = async (folder: LegacyBatchSubjectFolder) => {
    setMigratingId(folder.id);
    try {
      const db = requireDb();
      const wb = writeBatch(db);
      const subjectId = slugifyId(folder.subjectName, "sub");
      const subjectRef = doc(db, "batches", batch.id, "subjects", subjectId);

      wb.set(
        subjectRef,
        {
          batchId: batch.id,
          title: folder.subjectName,
          iconKey: folder.iconKey || "books",
          orderIndex: 1,
          chapterCount: folder.chapters.length,
          lectureCount: 0,
          pdfCount: folder.chapters.filter((c) => c.type.toUpperCase() === "PDF").length,
          latestUpdatedAtMillis: Date.now(),
        },
        { merge: true }
      );

      folder.chapters.forEach((ch, idx) => {
        const chapterId = ch.id ? slugifyId(ch.id, `ch_${idx + 1}`) : slugifyId(ch.title, `ch_${idx + 1}`);
        const chRef = doc(db, "batches", batch.id, "subjects", subjectId, "chapters", chapterId);
        wb.set(
          chRef,
          {
            batchId: batch.id,
            subjectId,
            title: ch.title,
            orderIndex: idx + 1,
            lectureCount: ch.type.toUpperCase() === "VIDEO" ? 1 : 0,
            pdfCount: ch.type.toUpperCase() === "PDF" ? 1 : 0,
            isNew: false,
            releasedAtMillis: Date.now(),
          },
          { merge: true }
        );
      });

      await wb.commit();
      toast(`Copied "${folder.subjectName}" (${folder.chapters.length} chapters) to Syllabus Tree!`);
      await onMigrated();
    } catch (e) {
      toast(e instanceof Error ? e.message : "Migration failed", "error");
    } finally {
      setMigratingId(null);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-extrabold text-ink">Legacy batch_chapters Manager</h2>
          <p className="text-xs text-muted">
            Older Android builds read flat <code className="font-mono text-slate">batch_chapters</code> folders. Edit them here or copy safely into the normalized Syllabus Tree.
          </p>
        </div>
        <Button
          variant="primary"
          onClick={() =>
            setDrawer({
              batchId: batch.id,
              subjectName: "",
              iconKey: "notices",
              chapters: [],
            })
          }
        >
          <Plus className="w-4 h-4" /> Add Legacy Folder
        </Button>
      </div>

      {loading ? (
        <SkeletonRows count={3} />
      ) : folders.length === 0 ? (
        <EmptyState
          icon={<Archive className="w-6 h-6" />}
          title="No legacy folders for this batch"
          description="You can create a legacy batch_chapters folder here if older app versions still read flat chapters."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {folders.map((folder) => (
            <Card key={folder.id} className="flex flex-col gap-3">
              <div className="flex items-start justify-between gap-2">
                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <h3 className="text-base font-extrabold text-ink truncate">
                      {folder.subjectName}
                    </h3>
                    <Badge tone="neutral">{folder.iconKey}</Badge>
                    <Badge tone="brand">{folder.chapters.length} items</Badge>
                  </div>
                  <p className="text-[11px] font-mono text-muted truncate mt-0.5">{folder.id}</p>
                </div>
                <div className="flex items-center gap-1 shrink-0">
                  <button
                    onClick={() => setDrawer(folder)}
                    className="p-1.5 rounded-lg text-muted hover:text-ink hover:bg-well"
                    title="Edit legacy folder"
                  >
                    <Edit3 className="w-4 h-4" />
                  </button>
                  <button
                    onClick={() => setPendingDelete(folder)}
                    className="p-1.5 rounded-lg text-muted hover:text-danger hover:bg-danger-soft"
                    title="Delete legacy folder"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>

              {folder.chapters.length > 0 && (
                <div className="space-y-1.5 max-h-44 overflow-y-auto pr-1">
                  {folder.chapters.map((ch, idx) => (
                    <div
                      key={`${ch.id}_${idx}`}
                      className="flex items-center justify-between gap-2 px-2.5 py-2 rounded-lg bg-canvas border border-border text-xs"
                    >
                      <div className="min-w-0 flex items-center gap-2">
                        {ch.isLocked ? (
                          <Lock className="w-3.5 h-3.5 text-warning shrink-0" />
                        ) : (
                          <Unlock className="w-3.5 h-3.5 text-success shrink-0" />
                        )}
                        <span className="font-bold text-ink truncate">{ch.title}</span>
                      </div>
                      <div className="flex items-center gap-1.5 shrink-0">
                        <Badge tone="neutral">{ch.type || "PDF"}</Badge>
                        {ch.url && isSafeHttpUrl(ch.url) && (
                          <a
                            href={ch.url}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="text-brand hover:underline"
                            title="Open resource"
                          >
                            <ExternalLink className="w-3.5 h-3.5" />
                          </a>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}

              <div className="pt-2 border-t border-border flex items-center justify-between gap-2">
                <span className="text-[11px] font-medium text-muted">
                  Non-destructive copy to new tree
                </span>
                <Button
                  size="sm"
                  variant="secondary"
                  loading={migratingId === folder.id}
                  onClick={() => handleCopyToNewTree(folder)}
                >
                  <FolderOutput className="w-3.5 h-3.5" /> Copy to New Tree
                </Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      {/* Drawer editor */}
      <Drawer
        open={Boolean(drawer)}
        onClose={() => setDrawer(null)}
        title={drawer?.id ? "Edit Legacy Folder" : "Create Legacy Folder"}
        subtitle={`Batch ID: ${batch.id}`}
        width="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setDrawer(null)}>
              Cancel
            </Button>
            <Button variant="primary" loading={saving} onClick={handleSave}>
              Save Legacy Folder
            </Button>
          </>
        }
      >
        {drawer && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <Field label="Subject Name" required>
                <Input
                  value={drawer.subjectName || ""}
                  onChange={(e) => setDrawer({ ...drawer, subjectName: e.target.value })}
                  placeholder="e.g., Notices & Planner"
                />
              </Field>
              <Field label="Icon Key">
                <Select
                  value={drawer.iconKey || "notices"}
                  onChange={(e) => setDrawer({ ...drawer, iconKey: e.target.value })}
                >
                  {ICON_KEYS.map((k) => (
                    <option key={k} value={k}>
                      {k}
                    </option>
                  ))}
                </Select>
              </Field>
            </div>

            <div className="border-t border-border pt-4 space-y-3">
              <div className="flex items-center justify-between">
                <h4 className="text-sm font-extrabold text-ink">
                  Chapters / Items ({drawer.chapters?.length || 0})
                </h4>
                <Button
                  size="sm"
                  variant="secondary"
                  onClick={() =>
                    setDrawer({
                      ...drawer,
                      chapters: [
                        ...(drawer.chapters || []),
                        {
                          id: "",
                          title: "",
                          subtitle: "",
                          type: "PDF",
                          durationOrPages: "",
                          url: "",
                          isLocked: false,
                        },
                      ],
                    })
                  }
                >
                  <Plus className="w-3.5 h-3.5" /> Add Row
                </Button>
              </div>

              {(drawer.chapters || []).map((ch, idx) => (
                <div
                  key={idx}
                  className="p-3 rounded-input bg-canvas border border-border space-y-2.5"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[11px] font-extrabold uppercase text-muted">
                      Item #{idx + 1}
                    </span>
                    <button
                      onClick={() => {
                        const next = (drawer.chapters || []).filter((_, i) => i !== idx);
                        setDrawer({ ...drawer, chapters: next });
                      }}
                      className="p-1 text-muted hover:text-danger"
                      title="Remove row"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <Input
                      placeholder="Title *"
                      value={ch.title}
                      onChange={(e) => {
                        const next = [...(drawer.chapters || [])];
                        next[idx] = { ...ch, title: e.target.value };
                        setDrawer({ ...drawer, chapters: next });
                      }}
                    />
                    <Input
                      placeholder="Subtitle"
                      value={ch.subtitle}
                      onChange={(e) => {
                        const next = [...(drawer.chapters || [])];
                        next[idx] = { ...ch, subtitle: e.target.value };
                        setDrawer({ ...drawer, chapters: next });
                      }}
                    />
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                    <Select
                      value={ch.type || "PDF"}
                      onChange={(e) => {
                        const next = [...(drawer.chapters || [])];
                        next[idx] = { ...ch, type: e.target.value };
                        setDrawer({ ...drawer, chapters: next });
                      }}
                    >
                      <option value="PDF">PDF</option>
                      <option value="VIDEO">VIDEO</option>
                      <option value="TEST">TEST</option>
                    </Select>
                    <Input
                      placeholder="Duration / Pages"
                      value={ch.durationOrPages}
                      onChange={(e) => {
                        const next = [...(drawer.chapters || [])];
                        next[idx] = { ...ch, durationOrPages: e.target.value };
                        setDrawer({ ...drawer, chapters: next });
                      }}
                    />
                    <div className="flex items-center px-1">
                      <Switch
                        checked={Boolean(ch.isLocked)}
                        onChange={(v) => {
                          const next = [...(drawer.chapters || [])];
                          next[idx] = { ...ch, isLocked: v };
                          setDrawer({ ...drawer, chapters: next });
                        }}
                        label="Locked"
                      />
                    </div>
                  </div>
                  <Input
                    placeholder="https://... (resource URL)"
                    value={ch.url}
                    onChange={(e) => {
                      const next = [...(drawer.chapters || [])];
                      next[idx] = { ...ch, url: e.target.value };
                      setDrawer({ ...drawer, chapters: next });
                    }}
                  />
                </div>
              ))}
            </div>
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={Boolean(pendingDelete)}
        title="Delete Legacy Folder?"
        description={`Remove "${pendingDelete?.subjectName}" from batch_chapters? This will not delete anything already copied into the Syllabus Tree.`}
        confirmLabel="Delete Folder"
        tone="danger"
        loading={saving}
        onCancel={() => setPendingDelete(null)}
        onConfirm={handleDelete}
      />
    </div>
  );
};
