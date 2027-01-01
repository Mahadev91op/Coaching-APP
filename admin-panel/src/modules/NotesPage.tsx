import React, { useMemo, useState } from "react";
import { Plus, Search, FileText, Pencil, Trash2, ExternalLink } from "lucide-react";
import { deleteDoc, doc, setDoc } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { NoteSamplePage, StandaloneNote } from "../lib/types";
import { formatInr, isSafeHttpUrl, slugifyId } from "../lib/utils";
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
  Switch,
  Textarea,
} from "../components/ui";

interface NotesPageProps {
  notes: StandaloneNote[];
  loading: boolean;
  onRefresh: () => Promise<void>;
}

function emptyNote(): StandaloneNote {
  return {
    id: "",
    title: "",
    subject: "Physics",
    category: "Class 12",
    medium: "Hindi",
    groupType: "Handwritten Notes",
    fileType: "pdf",
    chapterTitle: "",
    board: "Bihar Board",
    authorName: "DevSam Academy",
    pageCount: 20,
    rating: 4.8,
    mrpInr: 199,
    priceInr: 0,
    coverKey: "physics",
    coverUrl: "",
    pdfUrl: "",
    imageUrls: [],
    allowDownload: true,
    isEnabled: true,
    samplePages: [],
  };
}

export const NotesPage: React.FC<NotesPageProps> = ({ notes, loading, onRefresh }) => {
  const { toast } = useAdmin();
  const [search, setSearch] = useState("");
  const [filterType, setFilterType] = useState<"ALL" | "ENABLED" | "FREE" | "PAID">("ALL");
  const [editing, setEditing] = useState<StandaloneNote | null>(null);
  const [isNew, setIsNew] = useState(false);
  const [imageUrlsText, setImageUrlsText] = useState("");
  const [samplePagesJson, setSamplePagesJson] = useState("[]");
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<StandaloneNote | null>(null);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return notes.filter((n) => {
      if (filterType === "ENABLED" && n.isEnabled === false) return false;
      if (filterType === "FREE" && (n.priceInr || 0) > 0) return false;
      if (filterType === "PAID" && (n.priceInr || 0) <= 0) return false;
      if (!q) return true;
      return (
        (n.title || "").toLowerCase().includes(q) ||
        (n.subject || "").toLowerCase().includes(q) ||
        (n.category || "").toLowerCase().includes(q) ||
        (n.chapterTitle || "").toLowerCase().includes(q) ||
        (n.id || "").toLowerCase().includes(q)
      );
    });
  }, [notes, search, filterType]);

  const openCreate = () => {
    const draft = emptyNote();
    setEditing(draft);
    setImageUrlsText("");
    setSamplePagesJson("[]");
    setIsNew(true);
  };

  const openEdit = (note: StandaloneNote) => {
    setEditing({ ...note });
    setImageUrlsText((note.imageUrls || []).join("\n"));
    setSamplePagesJson(JSON.stringify(note.samplePages || [], null, 2));
    setIsNew(false);
  };

  const handleToggleEnabled = async (note: StandaloneNote) => {
    try {
      const db = requireDb();
      await setDoc(doc(db, "standaloneNotes", note.id), { isEnabled: !note.isEnabled }, { merge: true });
      toast(note.isEnabled ? "Note hidden from store" : "Note published to store");
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to update note status", "error");
    }
  };

  const handleSave = async () => {
    if (!editing) return;
    if (!editing.title.trim()) {
      toast("Note title is required.", "error");
      return;
    }
    const id = isNew ? slugifyId(editing.id || editing.title, "note") : editing.id;
    const urls = imageUrlsText
      .split(/\r?\n/)
      .map((u) => u.trim())
      .filter(Boolean);

    if (!isSafeHttpUrl(editing.coverUrl) || !isSafeHttpUrl(editing.pdfUrl)) {
      toast("Cover URL and PDF URL must use http:// or https://.", "error");
      return;
    }
    const invalidImageUrl = urls.find((u) => !isSafeHttpUrl(u));
    if (invalidImageUrl) {
      toast(`Invalid image URL: ${invalidImageUrl}`, "error");
      return;
    }

    let samplePages: NoteSamplePage[] = [];
    try {
      const parsed = JSON.parse(samplePagesJson || "[]");
      if (!Array.isArray(parsed)) throw new Error("Sample pages must be a JSON array.");
      samplePages = parsed;
    } catch (err) {
      toast(err instanceof Error ? err.message : "Invalid sample pages JSON.", "error");
      return;
    }

    const payload: StandaloneNote = {
      ...editing,
      id,
      title: editing.title.trim(),
      subject: editing.subject.trim(),
      category: editing.category.trim(),
      medium: editing.medium.trim(),
      groupType: editing.groupType.trim(),
      fileType: editing.fileType === "image" ? "image" : "pdf",
      chapterTitle: editing.chapterTitle.trim(),
      board: editing.board.trim(),
      authorName: editing.authorName.trim(),
      pageCount: Math.max(0, Number(editing.pageCount) || 0),
      rating: Math.min(5, Math.max(0, Number(editing.rating) || 0)),
      mrpInr: Math.max(0, Number(editing.mrpInr) || 0),
      priceInr: Math.max(0, Number(editing.priceInr) || 0),
      coverKey: editing.coverKey.trim() || "physics",
      coverUrl: editing.coverUrl.trim(),
      pdfUrl: editing.pdfUrl.trim(),
      imageUrls: urls,
      samplePages,
    };

    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(doc(db, "standaloneNotes", id), payload, { merge: true });
      toast(isNew ? "Note created in store" : "Note updated");
      setEditing(null);
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to save note", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      const db = requireDb();
      await deleteDoc(doc(db, "standaloneNotes", deleteTarget.id));
      toast("Note deleted");
      setDeleteTarget(null);
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to delete note", "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-5">
      <SectionHeader
        title="Notes Store"
        subtitle="Manage standalone handwritten PDFs, image notes, pricing, and download permissions."
        action={
          <Button variant="primary" onClick={openCreate}>
            <Plus className="w-4 h-4" /> Add Note
          </Button>
        }
      />

      <Card padded={false} className="overflow-hidden">
        <div className="p-4 border-b border-border flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
            <Input
              placeholder="Search title, subject, chapter, or ID..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="pl-9"
            />
          </div>
          <div className="flex items-center gap-1.5 flex-wrap">
            {(["ALL", "ENABLED", "FREE", "PAID"] as const).map((tab) => (
              <button
                key={tab}
                onClick={() => setFilterType(tab)}
                className={`h-9 px-3 rounded-lg text-xs font-bold border transition ${
                  filterType === tab
                    ? "bg-brand-soft text-brand border-brand/25"
                    : "bg-card text-slate border-border-strong hover:bg-well"
                }`}
              >
                {tab === "ALL" ? `All (${notes.length})` : tab}
              </button>
            ))}
          </div>
        </div>

        {loading ? (
          <div className="p-8 text-center text-sm text-muted">Loading notes...</div>
        ) : filtered.length === 0 ? (
          <div className="p-6">
            <EmptyState
              icon={<FileText className="w-6 h-6" />}
              title="No notes found"
              description="Create your first standalone PDF or image note to publish it in the DevSam Academy app."
              action={
                <Button variant="primary" onClick={openCreate}>
                  <Plus className="w-4 h-4" /> Add Note
                </Button>
              }
            />
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-well/70 border-b border-border text-[11px] font-extrabold uppercase tracking-wider text-muted">
                  <th className="px-4 py-3">Note</th>
                  <th className="px-4 py-3">Category</th>
                  <th className="px-4 py-3">Type</th>
                  <th className="px-4 py-3">Price</th>
                  <th className="px-4 py-3">Published</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border text-sm">
                {filtered.map((n) => (
                  <tr key={n.id} className="hover:bg-canvas/70">
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-3 min-w-[220px]">
                        {n.coverUrl && isSafeHttpUrl(n.coverUrl) ? (
                          <img
                            src={n.coverUrl}
                            alt={n.title}
                            className="w-10 h-12 rounded-lg object-cover border border-border shrink-0"
                          />
                        ) : (
                          <div className="w-10 h-12 rounded-lg bg-brand-soft text-brand flex items-center justify-center shrink-0">
                            <FileText className="w-4 h-4" />
                          </div>
                        )}
                        <div className="min-w-0">
                          <p className="font-extrabold text-ink truncate max-w-[280px]">{n.title}</p>
                          <p className="text-xs text-muted truncate">
                            {n.subject} • {n.pageCount} pgs • {n.medium}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3 text-slate font-semibold whitespace-nowrap">
                      {n.category}
                      <div className="text-[11px] text-muted">{n.groupType}</div>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap">
                      <Badge tone={n.fileType === "image" ? "warning" : "brand"}>
                        {n.fileType.toUpperCase()}
                      </Badge>
                    </td>
                    <td className="px-4 py-3 whitespace-nowrap tabular-nums">
                      {n.priceInr <= 0 ? (
                        <Badge tone="success">Free</Badge>
                      ) : (
                        <div>
                          <span className="font-extrabold text-ink">{formatInr(n.priceInr)}</span>
                          {n.mrpInr > n.priceInr && (
                            <span className="text-xs text-muted line-through ml-1.5">
                              {formatInr(n.mrpInr)}
                            </span>
                          )}
                        </div>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <Switch checked={n.isEnabled} onChange={() => handleToggleEnabled(n)} />
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-1.5">
                        {n.pdfUrl && isSafeHttpUrl(n.pdfUrl) && (
                          <a
                            href={n.pdfUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="w-9 h-9 rounded-lg border border-border-strong flex items-center justify-center text-slate hover:bg-well"
                            title="Open PDF"
                          >
                            <ExternalLink className="w-4 h-4" />
                          </a>
                        )}
                        <Button variant="secondary" size="sm" onClick={() => openEdit(n)}>
                          <Pencil className="w-3.5 h-3.5" /> Edit
                        </Button>
                        <Button variant="danger" size="sm" onClick={() => setDeleteTarget(n)}>
                          <Trash2 className="w-3.5 h-3.5" />
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <Drawer
        open={!!editing}
        onClose={() => setEditing(null)}
        title={isNew ? "Create Standalone Note" : `Edit: ${editing?.title || ""}`}
        subtitle="Writes directly to standaloneNotes/{noteId}"
        width="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditing(null)} disabled={saving}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handleSave} loading={saving}>
              {isNew ? "Publish Note" : "Save Changes"}
            </Button>
          </>
        }
      >
        {editing && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Note ID" hint={isNew ? "Leave blank to auto-generate from title" : "Immutable doc ID"}>
                <Input
                  value={editing.id}
                  disabled={!isNew}
                  onChange={(e) => setEditing({ ...editing, id: e.target.value })}
                  placeholder="physics_electrostatics_12"
                />
              </Field>
              <Field label="File Type" required>
                <Select
                  value={editing.fileType}
                  onChange={(e) => setEditing({ ...editing, fileType: e.target.value })}
                >
                  <option value="pdf">PDF Document</option>
                  <option value="image">Image Pages</option>
                </Select>
              </Field>
            </div>

            <Field label="Title" required>
              <Input
                value={editing.title}
                onChange={(e) => setEditing({ ...editing, title: e.target.value })}
                placeholder="Class 12 Physics Ch-1 Handwritten Notes"
              />
            </Field>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Field label="Subject">
                <Input
                  value={editing.subject}
                  onChange={(e) => setEditing({ ...editing, subject: e.target.value })}
                />
              </Field>
              <Field label="Category">
                <Input
                  value={editing.category}
                  onChange={(e) => setEditing({ ...editing, category: e.target.value })}
                  placeholder="Class 12"
                />
              </Field>
              <Field label="Medium">
                <Select
                  value={editing.medium}
                  onChange={(e) => setEditing({ ...editing, medium: e.target.value })}
                >
                  <option value="Hindi">Hindi</option>
                  <option value="English">English</option>
                  <option value="Hinglish">Hinglish</option>
                </Select>
              </Field>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Field label="Group Type">
                <Input
                  value={editing.groupType}
                  onChange={(e) => setEditing({ ...editing, groupType: e.target.value })}
                  placeholder="Handwritten Notes"
                />
              </Field>
              <Field label="Board">
                <Input
                  value={editing.board}
                  onChange={(e) => setEditing({ ...editing, board: e.target.value })}
                  placeholder="Bihar Board / NCERT"
                />
              </Field>
              <Field label="Author">
                <Input
                  value={editing.authorName}
                  onChange={(e) => setEditing({ ...editing, authorName: e.target.value })}
                />
              </Field>
            </div>

            <Field label="Chapter Title">
              <Input
                value={editing.chapterTitle}
                onChange={(e) => setEditing({ ...editing, chapterTitle: e.target.value })}
              />
            </Field>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
              <Field label="Sale Price (₹)">
                <Input
                  type="number"
                  min={0}
                  value={editing.priceInr}
                  onChange={(e) => setEditing({ ...editing, priceInr: Number(e.target.value) })}
                />
              </Field>
              <Field label="MRP (₹)">
                <Input
                  type="number"
                  min={0}
                  value={editing.mrpInr}
                  onChange={(e) => setEditing({ ...editing, mrpInr: Number(e.target.value) })}
                />
              </Field>
              <Field label="Pages">
                <Input
                  type="number"
                  min={0}
                  value={editing.pageCount}
                  onChange={(e) => setEditing({ ...editing, pageCount: Number(e.target.value) })}
                />
              </Field>
              <Field label="Rating (0-5)">
                <Input
                  type="number"
                  step="0.1"
                  min={0}
                  max={5}
                  value={editing.rating}
                  onChange={(e) => setEditing({ ...editing, rating: Number(e.target.value) })}
                />
              </Field>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Cover Key">
                <Input
                  value={editing.coverKey}
                  onChange={(e) => setEditing({ ...editing, coverKey: e.target.value })}
                  placeholder="physics"
                />
              </Field>
              <Field label="Cover Image URL" hint="https://...">
                <Input
                  value={editing.coverUrl}
                  onChange={(e) => setEditing({ ...editing, coverUrl: e.target.value })}
                  placeholder="https://..."
                />
              </Field>
            </div>

            <Field label="PDF URL" hint="Public or signed https:// PDF link">
              <Input
                value={editing.pdfUrl}
                onChange={(e) => setEditing({ ...editing, pdfUrl: e.target.value })}
                placeholder="https://..."
              />
            </Field>

            <Field label="Image URLs (one per line)" hint="Used when fileType = image">
              <Textarea
                rows={4}
                value={imageUrlsText}
                onChange={(e) => setImageUrlsText(e.target.value)}
                placeholder={"https://.../page1.jpg\nhttps://.../page2.jpg"}
                className="font-mono text-xs"
              />
            </Field>

            <Field label="Sample Preview Pages (JSON)" hint="Optional array of { pageNumber, heading, body, keyPoints, formulaBox }">
              <Textarea
                rows={4}
                value={samplePagesJson}
                onChange={(e) => setSamplePagesJson(e.target.value)}
                className="font-mono text-xs"
              />
            </Field>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 p-4 rounded-card border border-border bg-canvas">
              <Switch
                checked={editing.allowDownload}
                onChange={(v) => setEditing({ ...editing, allowDownload: v })}
                label="Allow Offline Download"
                description="Let enrolled students save PDF on device"
              />
              <Switch
                checked={editing.isEnabled}
                onChange={(v) => setEditing({ ...editing, isEnabled: v })}
                label="Published in App"
                description="Show in Notes Store immediately"
              />
            </div>
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Note?"
        description={`Remove "${deleteTarget?.title}" from standaloneNotes? Enrolled users may lose access to this metadata.`}
        confirmLabel="Delete Note"
        tone="danger"
        loading={saving}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
      />
    </div>
  );
};
