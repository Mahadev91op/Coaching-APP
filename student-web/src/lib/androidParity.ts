import type { BatchItem, StandaloneNote } from "./types";
import { isSafeHttpUrl } from "./utils";

/**
 * Deterministic Android banner artwork fallbacks (copied from app/src/main/res/drawable/).
 * Keeps every batch and note card visually vibrant even when bannerUrl is blank.
 */
export function resolveBatchArtwork(batch: Pick<BatchItem, "title" | "classTag" | "subjectsSummary" | "bannerUrl">): string {
  if (batch.bannerUrl && isSafeHttpUrl(batch.bannerUrl)) {
    return batch.bannerUrl;
  }
  const blob = `${batch.title || ""} ${batch.classTag || ""} ${batch.subjectsSummary || ""}`.toLowerCase();
  if (blob.includes("bio") || blob.includes("neet") || blob.includes("zoology") || blob.includes("botany")) {
    return "/images/batch-biology.jpg";
  }
  if (blob.includes("math") || blob.includes("jee") || blob.includes("iit") || blob.includes("engineering")) {
    return "/images/batch-maths.jpg";
  }
  if (blob.includes("ssc") || blob.includes("govt") || blob.includes("railway") || blob.includes("upsc") || blob.includes("bpsc") || blob.includes("police")) {
    return "/images/batch-ssc.jpg";
  }
  if (blob.includes("arts") || blob.includes("history") || blob.includes("polity") || blob.includes("geography") || blob.includes("hindi") || blob.includes("board") || blob.includes("humanities")) {
    return "/images/batch-arts.jpg";
  }
  if (blob.includes("physics") || blob.includes("chem") || blob.includes("science")) {
    return "/images/batch-physics.jpg";
  }
  return "/images/banner-batch.jpg";
}

export function resolveNoteArtwork(note: Pick<StandaloneNote, "coverUrl">): string {
  if (note.coverUrl && isSafeHttpUrl(note.coverUrl)) {
    return note.coverUrl;
  }
  return "/images/notes-bundle.jpg";
}

/**
 * Time-aware IST greeting mirroring Android IstStreakCalculator.greetingForIst().
 */
export function getIstGreeting(): string {
  try {
    const hourStr = new Intl.DateTimeFormat("en-US", {
      timeZone: "Asia/Kolkata",
      hour: "numeric",
      hour12: false,
    }).format(new Date());
    const hour = Number(hourStr);
    if (hour >= 4 && hour < 12) return "Good morning";
    if (hour >= 12 && hour < 17) return "Good afternoon";
    if (hour >= 17 && hour < 22) return "Good evening";
    return "Happy studying";
  } catch {
    return "Welcome back";
  }
}

/**
 * Browser Playback Resume Store mirroring Android PlaybackResumeStore.
 */
export interface PlaybackResumeEntry {
  batchId: string;
  batchTitle: string;
  lectureId: string;
  lectureTitle: string;
  subjectName?: string;
  updatedAtMillis: number;
}

const LS_RESUME_KEY = "devsam_student_resume_lecture";

export function getResumeEntry(): PlaybackResumeEntry | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(LS_RESUME_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<PlaybackResumeEntry>;
    if (!parsed.batchId || !parsed.lectureId || !parsed.lectureTitle) return null;
    return {
      batchId: parsed.batchId,
      batchTitle: parsed.batchTitle || "My Batch",
      lectureId: parsed.lectureId,
      lectureTitle: parsed.lectureTitle,
      subjectName: parsed.subjectName,
      updatedAtMillis: Number(parsed.updatedAtMillis) || Date.now(),
    };
  } catch {
    return null;
  }
}

export function saveResumeEntry(entry: Omit<PlaybackResumeEntry, "updatedAtMillis">): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(
      LS_RESUME_KEY,
      JSON.stringify({ ...entry, updatedAtMillis: Date.now() })
    );
  } catch {
    // ignore quota errors
  }
}

/**
 * White-label support metadata & LegalTopic sheets mirrored from Android WhiteLabelConfig.kt
 */
export const SUPPORT_CONFIG = {
  instituteName: "DevSam Academy",
  tagline: "Structured batches, real-time practice & crisp notes",
  email: "support@devsamacademy.in",
  whatsapp: "+91 98765 43210",
  whatsappDigits: "919876543210",
  hours: "Mon–Sat, 9:00 AM – 8:00 PM IST",
  referralDiscountPercent: 50,
};

export type LegalTopicKey = "about" | "privacy" | "terms" | "refund" | "contact";

export interface LegalTopicInfo {
  key: LegalTopicKey;
  title: string;
  subtitle: string;
  paragraphs: string[];
}

export const LEGAL_TOPICS: Record<LegalTopicKey, LegalTopicInfo> = {
  about: {
    key: "about",
    title: "About DevSam Academy",
    subtitle: "Official Learning Platform — Phone & Web",
    paragraphs: [
      "DevSam Academy delivers structured live & recorded batches, bilingual (Hindi & English) MCQ mock tests, handwritten PDF notes, and instant progress sync across Android and Web.",
      "Every course, lecture, test attempt, and bookmark stays safely linked to your verified Google account so you can study on your phone during commute and switch smoothly to your laptop at home.",
    ],
  },
  privacy: {
    key: "privacy",
    title: "Privacy Policy",
    subtitle: "Owner-Isolated Student Data Protection",
    paragraphs: [
      "We collect only the details needed to run your learning account: Google Sign-In name, email, optional phone number, target exam goal, enrolled courses, bookmarks, and test attempt records.",
      "Your personal profile, orders, enrollments, and test scores are protected by owner-isolated database security rules — other students cannot view or modify your data. We never sell student information to third parties.",
    ],
  },
  terms: {
    key: "terms",
    title: "Terms & Conditions",
    subtitle: "Fair Usage & Account Policy",
    paragraphs: [
      "All video lectures, DPPs, mock tests, and downloadable notes on DevSam Academy are licensed solely for personal academic preparation by the enrolled student.",
      "Sharing paid account credentials, re-uploading course videos, or redistributing paid PDF packs publicly may lead to suspension of access without refund.",
    ],
  },
  refund: {
    key: "refund",
    title: "Refund & Cancellation Policy",
    subtitle: "Transparent Support for Every Order",
    paragraphs: [
      "Please review batch details, teacher profiles, syllabus previews, and free demo lectures before purchasing.",
      "For duplicate transactions or accidental wrong-batch purchases, contact our support team within 48 hours with your Order Code and UTR/Payment ID. Verified duplicate charges are refunded or transferred promptly.",
    ],
  },
  contact: {
    key: "contact",
    title: "Contact & Help Desk",
    subtitle: SUPPORT_CONFIG.hours,
    paragraphs: [
      `Email: ${SUPPORT_CONFIG.email}`,
      `WhatsApp Support: ${SUPPORT_CONFIG.whatsapp}`,
      "Share your registered Google email and Order Code (for payment queries) so our team can assist you as quickly as possible.",
    ],
  },
};
