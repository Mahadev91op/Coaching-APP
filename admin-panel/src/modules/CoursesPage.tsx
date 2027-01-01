import React, { useEffect, useMemo, useState } from "react";
import { Plus, Search, BookOpen, Pencil, Trash2, Star } from "lucide-react";
import { collection, deleteDoc, doc, getDocs, setDoc } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { CourseItem } from "../lib/types";
import {
  extractYoutubeVideoId,
  formatInr,
  isSafeHttpUrl,
  slugifyId,
  youtubeThumbnail,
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

function emptyCourse(): CourseItem {
  return {
    id: "",
    title: "",
    subtitle: "",
    category: "Class 12",
    medium: "Hindi",
    instructorName: "DevSam Faculty",
    instructorRole: "Senior Educator",
    rating: 4.8,
    reviewCount: 0,
    mrpInr: 1999,
    priceInr: 999,
    durationLabel: "6 Months",
    highlights: [],
    thumbnailKey: "course_default",
    thumbnailUrl: "",
    sampleVideoId: "",
    featured: false,
    lessonCount: 0,
  };
}

export const CoursesPage: React.FC = () => {
  const { toast } = useAdmin();
  const [courses, setCourses] = useState<CourseItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [editing, setEditing] = useState<CourseItem | null>(null);
  const [isNew, setIsNew] = useState(false);
  const [highlightsText, setHighlightsText] = useState("");
  const [sampleVideoInput, setSampleVideoInput] = useState("");
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<CourseItem | null>(null);

  const loadCourses = async () => {
    setLoading(true);
    try {
      const db = requireDb();
      const snap = await getDocs(collection(db, "courses"));
      const items = snap.docs.map((d) => {
        const data = d.data() as Partial<CourseItem>;
        return {
          ...data,
          id: d.id,
          title: typeof data.title === "string" && data.title.trim() ? data.title : d.id,
        } as CourseItem;
      });
      items.sort(
        (a, b) =>
          Number(!!b.featured) - Number(!!a.featured) ||
          (a.title || "").localeCompare(b.title || "")
      );
      setCourses(items);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load courses", "error");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadCourses();
  }, []);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return courses;
    return courses.filter(
      (c) =>
        c.title.toLowerCase().includes(q) ||
        c.category.toLowerCase().includes(q) ||
        c.instructorName.toLowerCase().includes(q) ||
        c.id.toLowerCase().includes(q)
    );
  }, [courses, search]);

  const openCreate = () => {
    setEditing(emptyCourse());
    setHighlightsText("");
    setSampleVideoInput("");
    setIsNew(true);
  };

  const openEdit = (course: CourseItem) => {
    setEditing({ ...course });
    setHighlightsText((course.highlights || []).join("\n"));
    setSampleVideoInput(course.sampleVideoId || "");
    setIsNew(false);
  };

  const resolvedVideoId = extractYoutubeVideoId(sampleVideoInput, sampleVideoInput);

  const handleSave = async () => {
    if (!editing) return;
    if (!editing.title.trim()) {
      toast("Course title is required.", "error");
      return;
    }
    if (!isSafeHttpUrl(editing.thumbnailUrl)) {
      toast("Thumbnail URL must use http:// or https://.", "error");
      return;
    }

    const id = isNew ? slugifyId(editing.id || editing.title, "course") : editing.id;
    const videoId = extractYoutubeVideoId(sampleVideoInput, sampleVideoInput);
    const payload: CourseItem = {
      ...editing,
      id,
      title: editing.title.trim(),
      subtitle: editing.subtitle.trim(),
      category: editing.category.trim(),
      medium: editing.medium.trim(),
      instructorName: editing.instructorName.trim(),
      instructorRole: editing.instructorRole.trim(),
      rating: Math.min(5, Math.max(0, Number(editing.rating) || 0)),
      reviewCount: Math.max(0, Number(editing.reviewCount) || 0),
      mrpInr: Math.max(0, Number(editing.mrpInr) || 0),
      priceInr: Math.max(0, Number(editing.priceInr) || 0),
      durationLabel: editing.durationLabel.trim(),
      highlights: highlightsText
        .split(/\r?\n/)
        .map((h) => h.trim())
        .filter(Boolean),
      thumbnailKey: editing.thumbnailKey.trim() || "course_default",
      thumbnailUrl: editing.thumbnailUrl.trim(),
      sampleVideoId: videoId,
      lessonCount: Math.max(0, Number(editing.lessonCount) || 0),
    };

    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(doc(db, "courses", id), payload, { merge: true });
      toast(isNew ? "Course added to catalog" : "Course updated");
      setEditing(null);
      await loadCourses();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to save course", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      const db = requireDb();
      await deleteDoc(doc(db, "courses", deleteTarget.id));
      toast("Course deleted");
      setDeleteTarget(null);
      await loadCourses();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to delete course", "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-5">
      <SectionHeader
        title="Courses Catalog"
        subtitle="Manage home featured courses, instructors, demo video IDs, and pricing in courses/{courseId}."
        action={
          <Button variant="primary" onClick={openCreate}>
            <Plus className="w-4 h-4" /> Add Course
          </Button>
        }
      />

      <Card padded={false} className="overflow-hidden">
        <div className="p-4 border-b border-border flex items-center justify-between gap-3">
          <div className="relative flex-1 max-w-md">
            <Search className="w-4 h-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
            <Input
              placeholder="Search course title, category, or instructor..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              className="pl-9"
            />
          </div>
          <span className="text-xs font-bold text-muted tabular-nums">
            {filtered.length} course{filtered.length === 1 ? "" : "s"}
          </span>
        </div>

        {loading ? (
          <div className="p-8 text-center text-sm text-muted">Loading courses...</div>
        ) : filtered.length === 0 ? (
          <div className="p-6">
            <EmptyState
              icon={<BookOpen className="w-6 h-6" />}
              title="No courses found"
              description="Add catalog courses so students can browse and enroll from the app."
              action={
                <Button variant="primary" onClick={openCreate}>
                  <Plus className="w-4 h-4" /> Add Course
                </Button>
              }
            />
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4 p-4">
            {filtered.map((c) => (
              <div
                key={c.id}
                className="rounded-card border border-border-strong bg-card overflow-hidden flex flex-col"
              >
                <div className="relative h-36 bg-well">
                  {c.thumbnailUrl && isSafeHttpUrl(c.thumbnailUrl) ? (
                    <img
                      src={c.thumbnailUrl}
                      alt={c.title}
                      className="w-full h-full object-cover"
                    />
                  ) : c.sampleVideoId ? (
                    <img
                      src={youtubeThumbnail(c.sampleVideoId)}
                      alt={c.title}
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <div className="w-full h-full flex items-center justify-center text-muted">
                      <BookOpen className="w-8 h-8" />
                    </div>
                  )}
                  <div className="absolute top-2.5 left-2.5 flex items-center gap-1.5">
                    {c.featured && <Badge tone="warning">Featured</Badge>}
                    <Badge tone="neutral">{c.medium}</Badge>
                  </div>
                </div>
                <div className="p-4 flex-1 flex flex-col">
                  <p className="text-[11px] font-bold uppercase tracking-wider text-brand">
                    {c.category}
                  </p>
                  <h3 className="text-base font-extrabold text-ink mt-1 line-clamp-2">{c.title}</h3>
                  <p className="text-xs text-muted mt-0.5 line-clamp-1">{c.instructorName}</p>
                  <div className="flex items-center gap-2 mt-2 text-xs font-bold text-slate tabular-nums">
                    <span className="inline-flex items-center gap-1 text-warning">
                      <Star className="w-3.5 h-3.5 fill-current" /> {c.rating}
                    </span>
                    <span>•</span>
                    <span>{c.lessonCount} lessons</span>
                    <span>•</span>
                    <span>{c.durationLabel}</span>
                  </div>
                  <div className="flex items-center justify-between mt-4 pt-3 border-t border-border">
                    <div className="tabular-nums">
                      <span className="text-base font-extrabold text-ink">
                        {c.priceInr <= 0 ? "Free" : formatInr(c.priceInr)}
                      </span>
                      {c.mrpInr > c.priceInr && (
                        <span className="text-xs text-muted line-through ml-1.5">
                          {formatInr(c.mrpInr)}
                        </span>
                      )}
                    </div>
                    <div className="flex items-center gap-1.5">
                      <Button variant="secondary" size="sm" onClick={() => openEdit(c)}>
                        <Pencil className="w-3.5 h-3.5" /> Edit
                      </Button>
                      <Button variant="danger" size="sm" onClick={() => setDeleteTarget(c)}>
                        <Trash2 className="w-3.5 h-3.5" />
                      </Button>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      <Drawer
        open={!!editing}
        onClose={() => setEditing(null)}
        title={isNew ? "Add Course" : `Edit: ${editing?.title || ""}`}
        subtitle="Writes directly to courses/{courseId}"
        width="lg"
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditing(null)} disabled={saving}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handleSave} loading={saving}>
              {isNew ? "Create Course" : "Save Changes"}
            </Button>
          </>
        }
      >
        {editing && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Course ID" hint={isNew ? "Auto-generated if left empty" : "Immutable ID"}>
                <Input
                  value={editing.id}
                  disabled={!isNew}
                  onChange={(e) => setEditing({ ...editing, id: e.target.value })}
                  placeholder="jee_2026_foundation"
                />
              </Field>
              <Field label="Category">
                <Input
                  value={editing.category}
                  onChange={(e) => setEditing({ ...editing, category: e.target.value })}
                />
              </Field>
            </div>
            <Field label="Title" required>
              <Input
                value={editing.title}
                onChange={(e) => setEditing({ ...editing, title: e.target.value })}
              />
            </Field>
            <Field label="Subtitle">
              <Input
                value={editing.subtitle}
                onChange={(e) => setEditing({ ...editing, subtitle: e.target.value })}
              />
            </Field>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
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
              <Field label="Duration Label">
                <Input
                  value={editing.durationLabel}
                  onChange={(e) => setEditing({ ...editing, durationLabel: e.target.value })}
                  placeholder="6 Months"
                />
              </Field>
              <Field label="Lesson Count">
                <Input
                  type="number"
                  min={0}
                  value={editing.lessonCount}
                  onChange={(e) => setEditing({ ...editing, lessonCount: Number(e.target.value) })}
                />
              </Field>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Instructor Name">
                <Input
                  value={editing.instructorName}
                  onChange={(e) => setEditing({ ...editing, instructorName: e.target.value })}
                />
              </Field>
              <Field label="Instructor Role">
                <Input
                  value={editing.instructorRole}
                  onChange={(e) => setEditing({ ...editing, instructorRole: e.target.value })}
                />
              </Field>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
              <Field label="Price (₹)">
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
              <Field label="Rating">
                <Input
                  type="number"
                  step="0.1"
                  min={0}
                  max={5}
                  value={editing.rating}
                  onChange={(e) => setEditing({ ...editing, rating: Number(e.target.value) })}
                />
              </Field>
              <Field label="Reviews">
                <Input
                  type="number"
                  min={0}
                  value={editing.reviewCount}
                  onChange={(e) => setEditing({ ...editing, reviewCount: Number(e.target.value) })}
                />
              </Field>
            </div>
            <Field label="Thumbnail URL" hint="https:// image URL (optional)">
              <Input
                value={editing.thumbnailUrl}
                onChange={(e) => setEditing({ ...editing, thumbnailUrl: e.target.value })}
                placeholder="https://..."
              />
            </Field>
            <Field
              label="Sample YouTube URL or 11-char Video ID"
              hint={resolvedVideoId ? `Detected ID: ${resolvedVideoId}` : "Paste watch, youtu.be, live, or ID"}
            >
              <Input
                value={sampleVideoInput}
                onChange={(e) => setSampleVideoInput(e.target.value)}
                placeholder="https://youtu.be/..."
              />
            </Field>
            {resolvedVideoId && (
              <img
                src={youtubeThumbnail(resolvedVideoId)}
                alt="Video preview"
                className="w-48 h-28 object-cover rounded-lg border border-border-strong"
              />
            )}
            <Field label="Highlights (one per line)">
              <Textarea
                rows={4}
                value={highlightsText}
                onChange={(e) => setHighlightsText(e.target.value)}
                placeholder={"Live doubt sessions\nPDF notes included\nWeekly mock tests"}
              />
            </Field>
            <div className="p-4 rounded-card border border-border bg-canvas">
              <Switch
                checked={editing.featured}
                onChange={(v) => setEditing({ ...editing, featured: v })}
                label="Featured on Home"
                description="Prioritize this course in student carousels"
              />
            </div>
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Course?"
        description={`Delete "${deleteTarget?.title}" from the catalog?`}
        confirmLabel="Delete"
        tone="danger"
        loading={saving}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
      />
    </div>
  );
};
