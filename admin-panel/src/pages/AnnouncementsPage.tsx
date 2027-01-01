import React, { useMemo, useState } from "react";
import { Plus, Megaphone, Pin, Pencil, Trash2, ExternalLink } from "lucide-react";
import { deleteDoc, doc, setDoc } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { AnnouncementItem, BatchItem } from "../lib/types";
import {
  dateTimeLocalToMillis,
  formatIstDateTime,
  isSafeHttpUrl,
  millisToDateTimeLocal,
  slugifyId,
} from "../lib/utils";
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

interface AnnouncementsPageProps {
  announcements: AnnouncementItem[];
  batches: BatchItem[];
  loading: boolean;
  onRefresh: () => Promise<void>;
}

function emptyAnnouncement(): AnnouncementItem {
  const now = Date.now();
  return {
    id: "",
    batchId: "all",
    authorName: "DevSam Academy",
    title: "",
    message: "",
    category: "Batch Updates",
    priority: "NORMAL",
    isPinned: false,
    liveLink: "",
    ctaLabel: "Open Update",
    bannerUrl: "",
    postedLabel: "Just now",
    targetAudience: "All Students",
    createdAtMillis: now,
    expiresAtMillis: now + 7 * 24 * 60 * 60 * 1000,
    isActive: true,
  };
}

export const AnnouncementsPage: React.FC<AnnouncementsPageProps> = ({
  announcements,
  batches,
  loading,
  onRefresh,
}) => {
  const { toast } = useAdmin();
  const [filterBatch, setFilterBatch] = useState("ALL");
  const [editing, setEditing] = useState<AnnouncementItem | null>(null);
  const [isNew, setIsNew] = useState(false);
  const [expiryInput, setExpiryInput] = useState("");
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<AnnouncementItem | null>(null);

  const sorted = useMemo(() => {
    return [...announcements]
      .filter((a) => filterBatch === "ALL" || a.batchId === filterBatch)
      .sort(
        (a, b) =>
          Number(b.isPinned) - Number(a.isPinned) ||
          (b.createdAtMillis || 0) - (a.createdAtMillis || 0)
      );
  }, [announcements, filterBatch]);

  const openCreate = () => {
    const draft = emptyAnnouncement();
    setEditing(draft);
    setExpiryInput(millisToDateTimeLocal(draft.expiresAtMillis));
    setIsNew(true);
  };

  const openEdit = (item: AnnouncementItem) => {
    setEditing({ ...item });
    setExpiryInput(millisToDateTimeLocal(item.expiresAtMillis));
    setIsNew(false);
  };

  const handleQuickToggle = async (
    item: AnnouncementItem,
    field: "isActive" | "isPinned"
  ) => {
    try {
      const db = requireDb();
      await setDoc(doc(db, "announcements", item.id), { [field]: !item[field] }, { merge: true });
      toast(
        field === "isPinned"
          ? item.isPinned
            ? "Announcement unpinned"
            : "Announcement pinned"
          : item.isActive
          ? "Announcement paused"
          : "Announcement activated"
      );
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to update notice", "error");
    }
  };

  const handleSave = async () => {
    if (!editing) return;
    if (!editing.title.trim() || !editing.message.trim()) {
      toast("Title and message are required.", "error");
      return;
    }
    if (!isSafeHttpUrl(editing.liveLink) || !isSafeHttpUrl(editing.bannerUrl)) {
      toast("Live link and Banner URL must start with http:// or https://.", "error");
      return;
    }
    const id = isNew ? slugifyId(editing.id || editing.title, "notice") : editing.id;
    const payload: AnnouncementItem = {
      ...editing,
      id,
      batchId: editing.batchId || "all",
      authorName: editing.authorName.trim() || "DevSam Academy",
      title: editing.title.trim(),
      message: editing.message.trim(),
      liveLink: editing.liveLink.trim(),
      bannerUrl: editing.bannerUrl.trim(),
      ctaLabel: editing.ctaLabel.trim(),
      targetAudience: editing.targetAudience.trim(),
      createdAtMillis: isNew ? Date.now() : editing.createdAtMillis || Date.now(),
      expiresAtMillis: expiryInput ? dateTimeLocalToMillis(expiryInput) : 0,
    };

    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(doc(db, "announcements", id), payload, { merge: true });
      toast(isNew ? "Announcement published" : "Announcement updated");
      setEditing(null);
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to save announcement", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      const db = requireDb();
      await deleteDoc(doc(db, "announcements", deleteTarget.id));
      toast("Announcement deleted");
      setDeleteTarget(null);
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to delete notice", "error");
    } finally {
      setSaving(false);
    }
  };

  const priorityTone = (p: AnnouncementItem["priority"]) =>
    p === "URGENT" ? "danger" : p === "HIGH" ? "warning" : "neutral";

  return (
    <div className="space-y-5">
      <SectionHeader
        title="Announcements & Alerts"
        subtitle="Send batch-specific or global alerts with priority, pinning, CTA links, and IST expiry."
        action={
          <Button variant="primary" onClick={openCreate}>
            <Plus className="w-4 h-4" /> New Notice
          </Button>
        }
      />

      <Card className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 py-3.5">
        <div className="flex items-center gap-2 text-xs font-bold text-slate">
          <span>Filter target:</span>
          <Select
            value={filterBatch}
            onChange={(e) => setFilterBatch(e.target.value)}
            className="w-56 h-9 text-xs"
          >
            <option value="ALL">All notices ({announcements.length})</option>
            <option value="all">Global only (all batches)</option>
            {batches.map((b) => (
              <option key={b.id} value={b.id}>
                {b.title}
              </option>
            ))}
          </Select>
        </div>
        <span className="text-xs font-semibold text-muted">
          Expired notices automatically hide in student app feeds.
        </span>
      </Card>

      {loading ? (
        <div className="p-8 text-center text-sm text-muted">Loading announcements...</div>
      ) : sorted.length === 0 ? (
        <EmptyState
          icon={<Megaphone className="w-6 h-6" />}
          title="No announcements yet"
          description="Publish a live alert, exam reminder, or batch update for your students."
          action={
            <Button variant="primary" onClick={openCreate}>
              <Plus className="w-4 h-4" /> Create Announcement
            </Button>
          }
        />
      ) : (
        <div className="space-y-3">
          {sorted.map((item) => {
            const isExpired = item.expiresAtMillis > 0 && item.expiresAtMillis < Date.now();
            const batchName =
              item.batchId === "all"
                ? "All Batches"
                : batches.find((b) => b.id === item.batchId)?.title || item.batchId;
            return (
              <Card key={item.id} className={item.isPinned ? "border-brand/50" : ""}>
                <div className="flex flex-col md:flex-row md:items-start justify-between gap-4">
                  <div className="min-w-0 flex-1 space-y-1.5">
                    <div className="flex flex-wrap items-center gap-1.5">
                      {item.isPinned && (
                        <Badge tone="brand">
                          <Pin className="w-3 h-3" /> Pinned
                        </Badge>
                      )}
                      <Badge tone={priorityTone(item.priority)}>{item.priority}</Badge>
                      <Badge tone="neutral">{item.category}</Badge>
                      <Badge tone="neutral">{batchName}</Badge>
                      {isExpired && <Badge tone="danger">Expired</Badge>}
                      {!item.isActive && <Badge tone="warning">Paused</Badge>}
                    </div>
                    <h3 className="text-base font-extrabold text-ink">{item.title}</h3>
                    <p className="text-sm text-slate whitespace-pre-line">{item.message}</p>
                    <div className="flex flex-wrap items-center gap-3 text-xs text-muted pt-1">
                      <span>By {item.authorName}</span>
                      <span>•</span>
                      <span>Expires (IST): {formatIstDateTime(item.expiresAtMillis)}</span>
                      {item.liveLink && isSafeHttpUrl(item.liveLink) && (
                        <>
                          <span>•</span>
                          <a
                            href={item.liveLink}
                            target="_blank"
                            rel="noopener noreferrer"
                            className="inline-flex items-center gap-1 text-brand font-bold hover:underline"
                          >
                            {item.ctaLabel || "Open link"} <ExternalLink className="w-3 h-3" />
                          </a>
                        </>
                      )}
                    </div>
                  </div>

                  <div className="flex items-center gap-2 shrink-0 flex-wrap">
                    <Switch
                      checked={item.isActive}
                      onChange={() => handleQuickToggle(item, "isActive")}
                    />
                    <Button
                      variant={item.isPinned ? "primary" : "secondary"}
                      size="sm"
                      onClick={() => handleQuickToggle(item, "isPinned")}
                      title="Toggle Pin"
                    >
                      <Pin className="w-3.5 h-3.5" />
                    </Button>
                    <Button variant="secondary" size="sm" onClick={() => openEdit(item)}>
                      <Pencil className="w-3.5 h-3.5" /> Edit
                    </Button>
                    <Button variant="danger" size="sm" onClick={() => setDeleteTarget(item)}>
                      <Trash2 className="w-3.5 h-3.5" />
                    </Button>
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      <Drawer
        open={!!editing}
        onClose={() => setEditing(null)}
        title={isNew ? "Publish Announcement" : "Edit Announcement"}
        subtitle="Writes directly to announcements/{id}"
        width="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditing(null)} disabled={saving}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handleSave} loading={saving}>
              {isNew ? "Publish Notice" : "Save Changes"}
            </Button>
          </>
        }
      >
        {editing && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Target Batch">
                <Select
                  value={editing.batchId}
                  onChange={(e) => setEditing({ ...editing, batchId: e.target.value })}
                >
                  <option value="all">All Batches (Global)</option>
                  {batches.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.title}
                    </option>
                  ))}
                </Select>
              </Field>
              <Field label="Category">
                <Select
                  value={editing.category}
                  onChange={(e) => setEditing({ ...editing, category: e.target.value })}
                >
                  <option value="Live">Live</option>
                  <option value="Important">Important</option>
                  <option value="Batch Updates">Batch Updates</option>
                  <option value="Updates">Updates</option>
                </Select>
              </Field>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Priority">
                <Select
                  value={editing.priority}
                  onChange={(e) =>
                    setEditing({
                      ...editing,
                      priority: e.target.value as AnnouncementItem["priority"],
                    })
                  }
                >
                  <option value="NORMAL">Normal</option>
                  <option value="HIGH">High</option>
                  <option value="URGENT">Urgent</option>
                </Select>
              </Field>
              <Field label="Author Name">
                <Input
                  value={editing.authorName}
                  onChange={(e) => setEditing({ ...editing, authorName: e.target.value })}
                />
              </Field>
            </div>

            <Field label="Headline" required>
              <Input
                value={editing.title}
                onChange={(e) => setEditing({ ...editing, title: e.target.value })}
                placeholder="Tonight 7:00 PM Physics Live Doubt Session!"
              />
            </Field>

            <Field label="Message" required>
              <Textarea
                rows={4}
                value={editing.message}
                onChange={(e) => setEditing({ ...editing, message: e.target.value })}
                placeholder="Share schedule changes, test reminders, or important updates..."
              />
            </Field>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Action / Live Link" hint="Optional https:// link">
                <Input
                  value={editing.liveLink}
                  onChange={(e) => setEditing({ ...editing, liveLink: e.target.value })}
                  placeholder="https://youtube.com/live/..."
                />
              </Field>
              <Field label="CTA Button Label">
                <Input
                  value={editing.ctaLabel}
                  onChange={(e) => setEditing({ ...editing, ctaLabel: e.target.value })}
                  placeholder="Join Live Class"
                />
              </Field>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Banner Image URL" hint="Optional https:// image">
                <Input
                  value={editing.bannerUrl}
                  onChange={(e) => setEditing({ ...editing, bannerUrl: e.target.value })}
                  placeholder="https://..."
                />
              </Field>
              <Field label="Target Audience Label">
                <Input
                  value={editing.targetAudience}
                  onChange={(e) => setEditing({ ...editing, targetAudience: e.target.value })}
                />
              </Field>
            </div>

            <Field label="Expires At (Local / IST)" hint="Leave blank for no expiry">
              <Input
                type="datetime-local"
                value={expiryInput}
                onChange={(e) => setExpiryInput(e.target.value)}
              />
            </Field>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 p-4 rounded-card border border-border bg-canvas">
              <Switch
                checked={editing.isPinned}
                onChange={(v) => setEditing({ ...editing, isPinned: v })}
                label="Pin to Top"
                description="Keep at the top of student announcements"
              />
              <Switch
                checked={editing.isActive}
                onChange={(v) => setEditing({ ...editing, isActive: v })}
                label="Active"
                description="Visible in the Android app"
              />
            </div>
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Announcement?"
        description={`Delete "${deleteTarget?.title}" permanently?`}
        confirmLabel="Delete"
        tone="danger"
        loading={saving}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
      />
    </div>
  );
};
