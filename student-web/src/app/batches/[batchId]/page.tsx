"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import {
  ArrowLeft,
  Bookmark,
  Calendar,
  CheckCircle2,
  ChevronDown,
  Clock,
  ExternalLink,
  PlayCircle,
  Share2,
  ShieldCheck,
  Users,
} from "lucide-react";
import { doc, getDoc } from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type { BatchDemoVideo, BatchItem } from "@/lib/types";
import {
  discountPercent,
  extractYoutubeId,
  formatInr,
  isSafeHttpUrl,
  youtubeEmbedUrl,
  youtubeThumbnail,
} from "@/lib/utils";
import { Badge, Button, Card, EmptyState } from "@/components/ui";
import { resolveBatchArtwork } from "@/lib/androidParity";

export default function BatchDetailPage() {
  const params = useParams<{ batchId: string }>();
  const router = useRouter();
  const { user, isEnrolled, isBookmarked, toggleBookmark, openAuthModal } = useApp();

  const batchId = params?.batchId || "";
  const [batch, setBatch] = useState<BatchItem | null>(null);
  const [loading, setLoading] = useState(true);
  const [activeDemo, setActiveDemo] = useState<BatchDemoVideo | null>(null);
  const [openFaq, setOpenFaq] = useState<number | null>(0);

  useEffect(() => {
    const db = getClientDb();
    if (!db || !batchId) {
      setLoading(false);
      return;
    }
    getDoc(doc(db, "batches", batchId))
      .then((snap) => {
        if (snap.exists()) {
          const b = { id: snap.id, ...(snap.data() as Omit<BatchItem, "id">) };
          setBatch(b);
          if (b.demoVideos && b.demoVideos.length > 0) setActiveDemo(b.demoVideos[0]);
        }
      })
      .finally(() => setLoading(false));
  }, [batchId]);

  if (loading) {
    return <Card className="py-16 text-center text-sm text-muted">Loading batch details…</Card>;
  }

  if (!batch) {
    return (
      <EmptyState
        icon={<ShieldCheck className="w-6 h-6" />}
        title="Batch not found"
        description="This batch may have been moved or unpublished."
        action={
          <Link href="/batches">
            <Button variant="primary">Back to Batches</Button>
          </Link>
        }
      />
    );
  }

  const enrolled = isEnrolled(batch.id);
  const bookmarked = isBookmarked(batch.id);
  const off = discountPercent(batch.mrpInr, batch.salePriceInr);
  const demoVideoId = activeDemo
    ? extractYoutubeId(activeDemo.youtubeId, activeDemo.youtubeUrl)
    : "";

  const handleEnrollClick = () => {
    if (enrolled) {
      router.push(`/classroom/${batch.id}`);
      return;
    }
    if (!user) {
      openAuthModal("Sign in with Google to enroll and unlock this batch on phone & web.", () => {
        router.push(`/checkout/COURSE/${batch.id}`);
      });
      return;
    }
    router.push(`/checkout/COURSE/${batch.id}`);
  };

  const handleShareBatch = async () => {
    const url = typeof window !== "undefined" ? window.location.href : `https://gurukul-web-wheat.vercel.app/batches/${batch.id}`;
    const text = `Check out "${batch.title}" on DevSam Academy!`;
    if (typeof navigator !== "undefined" && typeof navigator.share === "function") {
      try {
        await navigator.share({ title: batch.title, text, url });
        return;
      } catch {
        // user cancelled share
      }
    }
    window.open(`https://wa.me/?text=${encodeURIComponent(`${text} ${url}`)}`, "_blank", "noopener,noreferrer");
  };

  return (
    <div className="space-y-6 pb-20 lg:pb-0 animate-fade-up">
      <div className="flex items-center justify-between gap-3">
        <Link
          href="/batches"
          className="inline-flex items-center gap-1.5 text-sm font-bold text-slate hover:text-ink"
        >
          <ArrowLeft className="w-4 h-4" /> Back to Batches
        </Link>
        <Button variant="secondary" size="sm" onClick={() => void handleShareBatch()}>
          <Share2 className="w-4 h-4" /> Share
        </Button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-start">
        {/* Left: Main Overview */}
        <div className="lg:col-span-2 space-y-6">
          <Card padded={false} className="overflow-hidden">
            <img
              src={resolveBatchArtwork(batch)}
              alt={batch.title}
              className="w-full h-56 sm:h-72 object-cover border-b border-border"
            />
            <div className="p-6 space-y-3">
              <div className="flex flex-wrap items-center gap-2">
                <Badge tone="brand">{batch.classTag}</Badge>
                <Badge tone="neutral">{batch.medium}</Badge>
                {batch.board && <Badge tone="neutral">{batch.board}</Badge>}
                {batch.statusLabel && <Badge tone="success">{batch.statusLabel}</Badge>}
              </div>
              <h1 className="text-2xl sm:text-3xl font-extrabold text-ink">{batch.title}</h1>
              {batch.subtitle && <p className="text-sm sm:text-base text-slate">{batch.subtitle}</p>}

              <div className="flex flex-wrap gap-4 pt-2 text-xs font-bold text-muted">
                {batch.startDateLabel && (
                  <span className="inline-flex items-center gap-1.5">
                    <Calendar className="w-4 h-4 text-brand" /> Starts {batch.startDateLabel}
                  </span>
                )}
                {batch.validityLabel && (
                  <span className="inline-flex items-center gap-1.5">
                    <Clock className="w-4 h-4 text-brand" /> {batch.validityLabel}
                  </span>
                )}
                {batch.subjectsSummary && (
                  <span className="inline-flex items-center gap-1.5">
                    <Users className="w-4 h-4 text-brand" /> {batch.subjectsSummary}
                  </span>
                )}
              </div>
            </div>
          </Card>

          {/* Highlights */}
          {batch.highlights && batch.highlights.length > 0 && (
            <Card className="space-y-3">
              <h2 className="text-lg font-extrabold text-ink">What You&apos;ll Get</h2>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                {batch.highlights.map((h, i) => (
                  <div key={i} className="flex items-start gap-2.5 text-sm text-slate">
                    <CheckCircle2 className="w-4 h-4 text-success shrink-0 mt-0.5" />
                    <span>{h}</span>
                  </div>
                ))}
              </div>
            </Card>
          )}

          {/* Inline Demo Video Player */}
          {batch.demoVideos && batch.demoVideos.length > 0 && (
            <Card className="space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-lg font-extrabold text-ink flex items-center gap-2">
                  <PlayCircle className="w-5 h-5 text-brand" /> Free Demo Lectures
                </h2>
                <Badge tone="brand">{batch.demoVideos.length} demos</Badge>
              </div>

              {activeDemo && demoVideoId && (
                <div className="space-y-3">
                  <div className="relative aspect-video w-full rounded-card overflow-hidden bg-black border border-border-strong">
                    <iframe
                      src={youtubeEmbedUrl(demoVideoId)}
                      title={activeDemo.title}
                      className="w-full h-full"
                      allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                      allowFullScreen
                    />
                  </div>
                  <div>
                    <h3 className="text-base font-extrabold text-ink">{activeDemo.title}</h3>
                    <p className="text-xs text-muted mt-0.5">
                      {activeDemo.subject} • {activeDemo.durationLabel} • {activeDemo.channelName}
                    </p>
                    {activeDemo.description && (
                      <p className="text-sm text-slate mt-2">{activeDemo.description}</p>
                    )}
                    {activeDemo.attachments && activeDemo.attachments.length > 0 && (
                      <div className="flex flex-wrap gap-2 mt-3">
                        {activeDemo.attachments
                          .filter((att) => isSafeHttpUrl(att.url))
                          .map((att, idx) => (
                            <a
                              key={idx}
                              href={att.url}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="inline-flex items-center gap-1.5 h-9 px-3 rounded-lg border border-border-strong bg-well text-xs font-bold text-ink hover:border-brand"
                            >
                              {att.title} <ExternalLink className="w-3.5 h-3.5 text-brand" />
                            </a>
                          ))}
                      </div>
                    )}
                  </div>
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-2">
                {batch.demoVideos.map((dv) => {
                  const vid = extractYoutubeId(dv.youtubeId, dv.youtubeUrl);
                  const isCurrent = activeDemo?.id === dv.id;
                  return (
                    <button
                      key={dv.id}
                      onClick={() => setActiveDemo(dv)}
                      className={`flex items-center gap-3 p-2.5 rounded-input border text-left transition ${
                        isCurrent
                          ? "border-brand bg-brand-soft/60"
                          : "border-border bg-canvas hover:bg-well"
                      }`}
                    >
                      {vid ? (
                        <img
                          src={youtubeThumbnail(vid)}
                          alt={dv.title}
                          className="w-20 h-12 rounded-lg object-cover shrink-0"
                        />
                      ) : (
                        <div className="w-20 h-12 rounded-lg bg-well flex items-center justify-center shrink-0">
                          <PlayCircle className="w-5 h-5 text-brand" />
                        </div>
                      )}
                      <div className="min-w-0">
                        <p className="text-xs font-extrabold text-ink truncate">{dv.title}</p>
                        <p className="text-[11px] text-muted truncate">
                          {dv.subject} • {dv.durationLabel}
                        </p>
                      </div>
                    </button>
                  );
                })}
              </div>
            </Card>
          )}

          {/* Faculty */}
          {batch.teachers && batch.teachers.length > 0 && (
            <Card className="space-y-3">
              <h2 className="text-lg font-extrabold text-ink">Faculty</h2>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {batch.teachers.map((t) => (
                  <div
                    key={t.id}
                    className="flex items-center gap-3 p-3.5 rounded-input border border-border bg-canvas"
                  >
                    <div className="w-11 h-11 rounded-full bg-brand-soft text-brand font-extrabold text-sm flex items-center justify-center shrink-0">
                      {t.initials || t.name.slice(0, 2).toUpperCase()}
                    </div>
                    <div className="min-w-0">
                      <p className="text-sm font-extrabold text-ink truncate">{t.name}</p>
                      <p className="text-xs text-muted truncate">
                        {t.subject} • {t.experienceLabel}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            </Card>
          )}

          {/* FAQs */}
          {batch.faqs && batch.faqs.length > 0 && (
            <Card className="space-y-2">
              <h2 className="text-lg font-extrabold text-ink mb-2">Frequently Asked Questions</h2>
              <div className="divide-y divide-border">
                {batch.faqs.map((faq, idx) => (
                  <div key={idx} className="py-3">
                    <button
                      onClick={() => setOpenFaq(openFaq === idx ? null : idx)}
                      className="w-full flex items-center justify-between gap-3 text-left"
                    >
                      <span className="text-sm font-extrabold text-ink">{faq.question}</span>
                      <ChevronDown
                        className={`w-4 h-4 text-muted shrink-0 transition-transform ${
                          openFaq === idx ? "rotate-180" : ""
                        }`}
                      />
                    </button>
                    {openFaq === idx && (
                      <p className="text-sm text-slate mt-2 leading-relaxed">{faq.answer}</p>
                    )}
                  </div>
                ))}
              </div>
            </Card>
          )}
        </div>

        {/* Right: Sticky Purchase Card */}
        <div className="lg:sticky lg:top-24 space-y-4">
          <Card className="space-y-4">
            {batch.offerBannerText && (
              <Badge tone="warning" className="w-full justify-center py-1">
                {batch.offerBannerText}
              </Badge>
            )}

            <div className="tabular-nums">
              <p className="text-xs font-bold uppercase tracking-wider text-muted">Batch Fee</p>
              <div className="flex items-baseline gap-2 mt-1">
                <span className="text-3xl font-extrabold text-ink">
                  {batch.salePriceInr <= 0 ? "Free" : formatInr(batch.salePriceInr)}
                </span>
                {batch.mrpInr > batch.salePriceInr && (
                  <span className="text-sm text-muted line-through">
                    {formatInr(batch.mrpInr)}
                  </span>
                )}
              </div>
              {off > 0 && (
                <p className="text-xs font-extrabold text-success mt-1">
                  You save {formatInr(batch.mrpInr - batch.salePriceInr)} ({off}% OFF)
                </p>
              )}
            </div>

            <Button
              variant={enrolled ? "success" : "primary"}
              size="lg"
              className="w-full"
              onClick={handleEnrollClick}
            >
              {enrolled ? "Go to Classroom →" : "Enroll Now"}
            </Button>

            <Button
              variant="secondary"
              className="w-full"
              onClick={() =>
                void toggleBookmark({
                  noteId: batch.id,
                  title: batch.title,
                  subject: batch.classTag || "Batch",
                  itemType: "BATCH",
                  subtitle: batch.subtitle,
                  bannerUrl: resolveBatchArtwork(batch),
                })
              }
            >
              <Bookmark className={`w-4 h-4 ${bookmarked ? "fill-current text-brand" : ""}`} />
              {bookmarked ? "Saved in Bookmarks" : "Save for Later"}
            </Button>

            {batch.otherDetails && batch.otherDetails.length > 0 && (
              <div className="pt-3 border-t border-border space-y-2 text-xs">
                {batch.otherDetails.map((od, i) => (
                  <div key={i} className="flex items-center justify-between gap-2">
                    <span className="text-muted font-bold">{od.label}</span>
                    <span className="text-ink font-extrabold text-right">{od.value}</span>
                  </div>
                ))}
              </div>
            )}

            <p className="text-[11px] text-center text-muted pt-1">
              Instant sync between Android app & Website • UPI QR & Razorpay supported
            </p>
          </Card>
        </div>
      </div>

      {/* Sticky Mobile Enroll Bar (mirrors Android BatchDetailScreen bottom bar) */}
      <div className="lg:hidden fixed bottom-[60px] inset-x-0 z-20 bg-card/95 backdrop-blur-md border-t border-border-strong px-4 py-2.5 pb-safe">
        <div className="flex items-center justify-between gap-3 max-w-xl mx-auto">
          <div className="min-w-0 tabular-nums">
            <div className="flex items-baseline gap-1.5">
              <span className="text-lg font-extrabold text-ink">
                {batch.salePriceInr <= 0 ? "Free" : formatInr(batch.salePriceInr)}
              </span>
              {batch.mrpInr > batch.salePriceInr && (
                <span className="text-xs text-muted line-through">
                  {formatInr(batch.mrpInr)}
                </span>
              )}
            </div>
            {off > 0 && (
              <p className="text-[11px] font-extrabold text-success leading-none">{off}% OFF</p>
            )}
          </div>
          <Button
            variant={enrolled ? "success" : "primary"}
            size="md"
            onClick={handleEnrollClick}
            className="shrink-0 px-5"
          >
            {enrolled ? "Open Classroom" : "Enroll Now"}
          </Button>
        </div>
      </div>
    </div>
  );
}
