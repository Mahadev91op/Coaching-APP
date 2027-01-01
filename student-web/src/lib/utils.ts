import type { CategoryOption } from "./types";

export function isSafeHttpUrl(raw?: string | null): boolean {
  const trimmed = (raw || "").trim();
  if (!trimmed) return false;
  try {
    const parsed = new URL(trimmed);
    return parsed.protocol === "https:" || parsed.protocol === "http:";
  } catch {
    return false;
  }
}

export function extractYoutubeId(explicitId?: string | null, rawUrl?: string | null): string {
  const cleanId = (explicitId || "").trim();
  if (/^[a-zA-Z0-9_-]{11}$/.test(cleanId)) return cleanId;
  const url = (rawUrl || "").trim();
  if (!url) return "";
  const patterns = [
    /[?&]v=([a-zA-Z0-9_-]{11})/,
    /youtu\.be\/([a-zA-Z0-9_-]{11})/,
    /embed\/([a-zA-Z0-9_-]{11})/,
    /live\/([a-zA-Z0-9_-]{11})/,
    /shorts\/([a-zA-Z0-9_-]{11})/,
  ];
  for (const p of patterns) {
    const m = url.match(p);
    if (m?.[1]) return m[1];
  }
  return "";
}

export function youtubeEmbedUrl(videoId: string): string {
  if (!/^[a-zA-Z0-9_-]{11}$/.test(videoId)) return "";
  return `https://www.youtube-nocookie.com/embed/${videoId}?rel=0&modestbranding=1`;
}

export function youtubeThumbnail(videoId?: string | null): string {
  if (!videoId || !/^[a-zA-Z0-9_-]{11}$/.test(videoId)) return "";
  return `https://img.youtube.com/vi/${videoId}/hqdefault.jpg`;
}

export function formatInr(amount?: number | null): string {
  const safe = Number.isFinite(Number(amount)) ? Number(amount) : 0;
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(safe);
}

export function discountPercent(mrp: number, sale: number): number {
  if (!mrp || mrp <= sale || sale < 0) return 0;
  return Math.round(((mrp - sale) / mrp) * 100);
}

export function formatDuration(seconds?: number | null): string {
  const s = Math.max(0, Math.floor(Number(seconds) || 0));
  if (s === 0) return "Live";
  const hrs = Math.floor(s / 3600);
  const mins = Math.floor((s % 3600) / 60);
  const secs = s % 60;
  const pad = (n: number) => String(n).padStart(2, "0");
  return hrs > 0 ? `${hrs}:${pad(mins)}:${pad(secs)}` : `${pad(mins)}:${pad(secs)}`;
}

export function formatExamTimer(seconds: number): string {
  const safe = Math.max(0, Math.floor(seconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
}

export function formatMarks(value: number): string {
  const safe = Number.isFinite(value) ? value : 0;
  if (Math.abs(safe - Math.round(safe)) < 0.001) return String(Math.round(safe));
  return safe.toFixed(2).replace(/0+$/, "").replace(/\.$/, "");
}

export function formatIstDateTime(millis?: number | null): string {
  if (!millis || millis <= 0) return "—";
  return new Intl.DateTimeFormat("en-IN", {
    timeZone: "Asia/Kolkata",
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(millis));
}

export function formatTimestamp(ts?: { seconds?: number } | null): string {
  if (!ts?.seconds) return "—";
  return formatIstDateTime(ts.seconds * 1000);
}

export function todayIstDateKey(): string {
  return new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(new Date());
}

export function buildReferralCode(name: string, uid: string): string {
  const prefix = (name || "DEV")
    .toUpperCase()
    .replace(/[^A-Z]/g, "")
    .slice(0, 4)
    .padEnd(3, "X");
  const suffix = uid.replace(/[^a-zA-Z0-9]/g, "").toUpperCase().slice(0, 5);
  return `${prefix}${suffix}`.slice(0, 12);
}

export function generateOrderCode(): string {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let out = "DSA";
  for (let i = 0; i < 6; i++) out += chars[Math.floor(Math.random() * chars.length)];
  return out;
}

export function normalizeCategory(raw?: string | null): CategoryOption {
  const val = (raw || "").trim();
  if (val === "Class 11" || val === "Class 12" || val === "JEE/NEET" || val === "College" || val === "All") {
    return val;
  }
  if (/11/i.test(val)) return "Class 11";
  if (/12/i.test(val)) return "Class 12";
  if (/jee|neet/i.test(val)) return "JEE/NEET";
  if (/college|ug|ba|bsc|bcom/i.test(val)) return "College";
  return "All";
}

export function matchesGoalFilter(
  category: CategoryOption,
  goalLabel: string | null | undefined,
  fields: { classTag?: string; category?: string; title?: string; goalTags?: string[] }
): boolean {
  if (category === "All" && !goalLabel) return true;
  const hay = [
    fields.classTag || "",
    fields.category || "",
    fields.title || "",
    ...(fields.goalTags || []),
  ]
    .join(" ")
    .toLowerCase();

  if (category !== "All") {
    if (category === "Class 11" && !hay.includes("11")) return false;
    if (category === "Class 12" && !hay.includes("12")) return false;
    if (category === "JEE/NEET" && !/(jee|neet|dropper|iit|medical)/.test(hay)) return false;
    if (category === "College" && !/(college|ug|b\.?sc|b\.?a|b\.?com|semester)/.test(hay)) return false;
  }
  return true;
}

export function buildUpiUri(params: {
  upiId: string;
  merchantName: string;
  amountInr: number;
  note: string;
  ref: string;
}): string {
  const q = new URLSearchParams({
    pa: params.upiId.trim(),
    pn: params.merchantName.trim() || "DevSam Academy",
    am: String(Math.max(1, Math.round(params.amountInr))),
    cu: "INR",
    tn: params.note.slice(0, 60),
    tr: params.ref.slice(0, 35),
  });
  return `upi://pay?${q.toString()}`;
}
