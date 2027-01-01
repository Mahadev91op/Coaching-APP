"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import {
  ArrowLeft,
  Bookmark,
  Download,
  ExternalLink,
  FileText,
  Lock,
  Share2,
} from "lucide-react";
import { doc, getDoc } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type { StandaloneNote } from "@/lib/types";
import { formatInr, isSafeHttpUrl } from "@/lib/utils";
import { resolveNoteArtwork } from "@/lib/androidParity";
import { Badge, Button, Card, EmptyState } from "@/components/ui";

export default function NoteReaderPage() {
  const params = useParams<{ noteId: string }>();
  const router = useRouter();
  const { user, isEnrolled, isBookmarked, toggleBookmark, openAuthModal } = useApp();

  const noteId = params?.noteId || "";
  const [note, setNote] = useState<StandaloneNote | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const db = getClientDb();
    if (!db || !noteId) {
      setLoading(false);
      return;
    }
    getDoc(doc(db, "standaloneNotes", noteId))
      .then((snap) => {
        if (snap.exists()) {
          setNote({ id: snap.id, ...(snap.data() as Omit<StandaloneNote, "id">) });
        }
      })
      .finally(() => setLoading(false));
  }, [noteId]);

  if (loading) {
    return <Card className="py-16 text-center text-sm text-muted">Loading note…</Card>;
  }

  if (!note) {
    return (
      <EmptyState
        icon={<FileText className="w-6 h-6" />}
        title="Note not found"
        description="This note pack may have been unpublished."
        action={
          <Link href="/notes">
            <Button variant="primary">Back to Notes Store</Button>
          </Link>
        }
      />
    );
  }

  const unlocked = (note.priceInr || 0) <= 0 || isEnrolled(note.id);
  const saved = isBookmarked(note.id);
  const safePdf = isSafeHttpUrl(note.pdfUrl);
  const safeImages = (note.imageUrls || []).filter((u) => isSafeHttpUrl(u));

  const handleBuy = () => {
    if (!user) {
      openAuthModal("Sign in with Google to buy and unlock this note pack.", () => {
        router.push(`/checkout/NOTE/${note.id}`);
      });
      return;
    }
    router.push(`/checkout/NOTE/${note.id}`);
  };

  return (
    <div className="space-y-6 animate-fade-up max-w-5xl mx-auto">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Link
          href="/notes"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-slate hover:text-ink"
        >
          <ArrowLeft className="w-4 h-4" /> Notes Store
        </Link>
        <div className="flex items-center gap-2 flex-wrap">
          <Button
            variant="secondary"
            size="sm"
            onClick={async () => {
              const url = typeof window !== "undefined" ? window.location.href : `https://gurukul-web-wheat.vercel.app/notes/${note.id}`;
              const text = `Read "${note.title}" on DevSam Academy Notes Store!`;
              if (typeof navigator !== "undefined" && typeof navigator.share === "function") {
                try {
                  await navigator.share({ title: note.title, text, url });
                  return;
                } catch {
                  // cancelled
                }
              }
              window.open(`https://wa.me/?text=${encodeURIComponent(`${text} ${url}`)}`, "_blank", "noopener,noreferrer");
            }}
          >
            <Share2 className="w-4 h-4" />
            <span className="hidden sm:inline">Share</span>
          </Button>
          <Button
            variant="secondary"
            size="sm"
            onClick={() =>
              void toggleBookmark({
                noteId: note.id,
                title: note.title,
                subject: note.subject || "Notes",
                itemType: "NOTE",
                subtitle: note.chapterTitle,
                bannerUrl: resolveNoteArtwork(note),
              })
            }
          >
            <Bookmark className={`w-4 h-4 ${saved ? "fill-current text-brand" : ""}`} />
            {saved ? "Saved" : "Bookmark"}
          </Button>
          {unlocked && note.allowDownload && safePdf && (
            <a
              href={note.pdfUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="press-scale inline-flex items-center gap-1.5 h-9 px-3 rounded-lg bg-brand text-white text-xs font-bold"
            >
              <Download className="w-3.5 h-3.5" /> Open / Download PDF
            </a>
          )}
        </div>
      </div>

      <Card className="flex flex-col sm:flex-row sm:items-center gap-4">
        <img
          src={resolveNoteArtwork(note)}
          alt={note.title}
          className="w-24 h-28 rounded-input object-cover border border-border shrink-0 bg-well"
        />
        <div className="space-y-2 min-w-0">
          <div className="flex flex-wrap gap-1.5">
            <Badge tone="brand">{note.subject}</Badge>
            <Badge tone="neutral">{note.category}</Badge>
            <Badge tone="neutral">{note.medium}</Badge>
            {note.board && <Badge tone="neutral">{note.board}</Badge>}
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-ink">{note.title}</h1>
          <p className="text-xs text-muted">
            By {note.authorName || "DevSam Academy"} • {note.pageCount} pages
            {note.chapterTitle ? ` • ${note.chapterTitle}` : ""}
          </p>
        </div>
      </Card>

      {!unlocked ? (
        <Card className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-warning/35 bg-warning-soft/40">
          <div className="flex items-start gap-3">
            <Lock className="w-5 h-5 text-warning shrink-0 mt-0.5" />
            <div>
              <p className="text-base font-extrabold text-ink">
                Full PDF is locked — {formatInr(note.priceInr)}
              </p>
              <p className="text-xs text-slate">
                Purchase once to unlock lifetime web & Android reading access.
              </p>
            </div>
          </div>
          <Button variant="primary" onClick={handleBuy}>
            Unlock for {formatInr(note.priceInr)}
          </Button>
        </Card>
      ) : note.fileType === "image" && safeImages.length > 0 ? (
        <div className="space-y-4">
          {safeImages.map((imgUrl, idx) => (
            <Card key={idx} padded={false} className="overflow-hidden">
              <div className="px-4 py-2 border-b border-border bg-well text-xs font-bold text-muted">
                Page {idx + 1} of {safeImages.length}
              </div>
              <img src={imgUrl} alt={`${note.title} page ${idx + 1}`} className="w-full h-auto" />
            </Card>
          ))}
        </div>
      ) : safePdf ? (
        <Card padded={false} className="overflow-hidden">
          <div className="px-4 py-2.5 border-b border-border bg-well flex flex-wrap items-center justify-between gap-2">
            <span className="text-xs font-extrabold text-slate">Document Viewer</span>
            <a
              href={note.pdfUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 text-xs font-bold text-brand hover:underline"
            >
              Open Full Screen PDF <ExternalLink className="w-3.5 h-3.5" />
            </a>
          </div>
          <div className="sm:hidden p-4 bg-brand-soft/40 border-b border-border flex items-center justify-between gap-3">
            <p className="text-xs font-semibold text-slate">
              For smoother pinch-zoom on phone, open the PDF full screen.
            </p>
            <a
              href={note.pdfUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="press-scale h-9 px-3 rounded-lg bg-brand text-white text-xs font-extrabold inline-flex items-center shrink-0"
            >
              Open PDF
            </a>
          </div>
          <iframe
            src={note.pdfUrl}
            title={note.title}
            className="w-full h-[65vh] sm:h-[78vh] bg-card"
          />
        </Card>
      ) : (
        <EmptyState
          icon={<FileText className="w-6 h-6" />}
          title="Preview content below"
          description="Full document URL is not attached yet."
        />
      )}

      {/* Sample Preview Pages (always visible for preview) */}
      {note.samplePages && note.samplePages.length > 0 && (
        <div className="space-y-3">
          <h2 className="text-lg font-extrabold text-ink">Sample Preview Pages</h2>
          {note.samplePages.map((pg, i) => (
            <Card key={i} className="space-y-2.5">
              <Badge tone="neutral">Page {pg.pageNumber}</Badge>
              <h3 className="text-base font-extrabold text-ink">{pg.heading}</h3>
              <p className="text-sm text-slate whitespace-pre-line">{pg.body}</p>
              {pg.keyPoints && pg.keyPoints.length > 0 && (
                <ul className="list-disc list-inside text-xs text-slate space-y-1">
                  {pg.keyPoints.map((kp, kIdx) => (
                    <li key={kIdx}>{kp}</li>
                  ))}
                </ul>
              )}
              {pg.formulaBox && (
                <div className="p-3 rounded-lg bg-brand-soft border border-brand/25 text-xs font-mono font-bold text-brand">
                  {pg.formulaBox}
                </div>
              )}
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
