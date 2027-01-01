import type { McqQuestion } from "./types";

/**
 * Extracts a clean 11-character YouTube ID from watch, youtu.be, embed, live, or shorts URLs.
 */
export function extractYoutubeVideoId(explicitId: string, rawUrl: string): string {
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

export function youtubeThumbnail(videoId: string): string {
  return videoId ? `https://img.youtube.com/vi/${videoId}/hqdefault.jpg` : "";
}

/**
 * Strict URL sanitizer allowing only http/https schemes (blocks javascript:, data:, vbscript:).
 */
export function isSafeHttpUrl(raw: string): boolean {
  const trimmed = (raw || "").trim();
  if (!trimmed) return true; // empty allowed for optional URLs
  try {
    const parsed = new URL(trimmed);
    return parsed.protocol === "https:" || parsed.protocol === "http:";
  } catch {
    return false;
  }
}

export function slugifyId(raw: string, fallbackPrefix = "item"): string {
  const clean = raw
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9_-]+/g, "_")
    .replace(/^_+|_+$/g, "")
    .slice(0, 64);
  return clean || `${fallbackPrefix}_${Date.now().toString(36)}`;
}

export function formatInr(amount: number): string {
  const safe = Number.isFinite(amount) ? amount : 0;
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0,
  }).format(safe);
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

export function formatDuration(seconds: number): string {
  if (!seconds || seconds <= 0) return "Live";
  const hrs = Math.floor(seconds / 3600);
  const mins = Math.floor((seconds % 3600) / 60);
  const secs = seconds % 60;
  const pad = (n: number) => String(n).padStart(2, "0");
  return hrs > 0 ? `${hrs}:${pad(mins)}:${pad(secs)}` : `${pad(mins)}:${pad(secs)}`;
}

export function millisToDateTimeLocal(millis: number): string {
  if (!millis || millis <= 0) return "";
  const d = new Date(millis);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export function dateTimeLocalToMillis(value: string): number {
  if (!value) return 0;
  const parsed = new Date(value).getTime();
  return Number.isFinite(parsed) ? parsed : 0;
}

export function downloadTextFile(filename: string, content: string, mime = "text/plain;charset=utf-8") {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

export interface ParsedMcqRow {
  rowNumber: number;
  question: McqQuestion;
  errors: string[];
}

function validateQuestion(q: McqQuestion, rowNumber: number): ParsedMcqRow {
  const errors: string[] = [];
  if (!q.questionEn.trim() && !q.questionHi.trim()) {
    errors.push("Missing question text (Hindi or English required).");
  }
  const hasEnOpts = q.optionsEn.filter((o) => o.trim()).length >= 2;
  const hasHiOpts = q.optionsHi.filter((o) => o.trim()).length >= 2;
  if (!hasEnOpts && !hasHiOpts) {
    errors.push("Need at least 2 options.");
  }
  const maxOpt = Math.max(q.optionsEn.length, q.optionsHi.length) - 1;
  if (!Number.isInteger(q.correctIndex) || q.correctIndex < 0 || q.correctIndex > Math.max(maxOpt, 3)) {
    errors.push("correctIndex must be an integer between 0 and 3.");
  }
  return { rowNumber, question: q, errors };
}

/**
 * RFC-4180 aware CSV line splitter supporting quoted commas and escaped double quotes.
 */
function splitCsvLine(line: string): string[] {
  const out: string[] = [];
  let current = "";
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (ch === '"') {
      if (inQuotes && line[i + 1] === '"') {
        current += '"';
        i++;
      } else {
        inQuotes = !inQuotes;
      }
    } else if (ch === "," && !inQuotes) {
      out.push(current.trim());
      current = "";
    } else {
      current += ch;
    }
  }
  out.push(current.trim());
  return out;
}

export function parseMcqJson(raw: string, startOrderIndex = 1): ParsedMcqRow[] {
  const parsed = JSON.parse(raw);
  if (!Array.isArray(parsed)) {
    throw new Error("JSON must be an array of question objects.");
  }
  return parsed.slice(0, 300).map((item, idx) => {
    const obj = (item && typeof item === "object" ? item : {}) as Record<string, unknown>;
    const toStr = (v: unknown) => (typeof v === "string" ? v.trim() : v != null ? String(v).trim() : "");
    const toStrArr = (v: unknown) => (Array.isArray(v) ? v.map(toStr).slice(0, 6) : []);
    const correctRaw = Number(obj.correctIndex);
    const q: McqQuestion = {
      id: slugifyId(toStr(obj.id) || `q_${Date.now().toString(36)}_${idx + 1}`, "q"),
      orderIndex: Number.isFinite(Number(obj.orderIndex)) ? Number(obj.orderIndex) : startOrderIndex + idx,
      questionHi: toStr(obj.questionHi),
      questionEn: toStr(obj.questionEn),
      optionsHi: toStrArr(obj.optionsHi),
      optionsEn: toStrArr(obj.optionsEn),
      correctIndex: Number.isFinite(correctRaw) ? Math.trunc(correctRaw) : -1,
      explanationHi: toStr(obj.explanationHi),
      explanationEn: toStr(obj.explanationEn),
      subjectTag: toStr(obj.subjectTag),
    };
    return validateQuestion(q, idx + 1);
  });
}

export function parseMcqCsv(raw: string, startOrderIndex = 1): ParsedMcqRow[] {
  const lines = raw
    .replace(/\r\n/g, "\n")
    .split("\n")
    .map((l) => l.trim())
    .filter(Boolean);
  if (lines.length < 2) {
    throw new Error("CSV must include a header row and at least one question row.");
  }
  const headers = splitCsvLine(lines[0]).map((h) => h.toLowerCase());
  const col = (name: string) => headers.indexOf(name.toLowerCase());

  const rows: ParsedMcqRow[] = [];
  for (let i = 1; i < Math.min(lines.length, 301); i++) {
    const cells = splitCsvLine(lines[i]);
    const get = (name: string) => {
      const c = col(name);
      return c >= 0 ? (cells[c] || "").trim() : "";
    };
    const optionsHi = [get("optionA_Hi"), get("optionB_Hi"), get("optionC_Hi"), get("optionD_Hi")].filter(
      (v, idx, arr) => v !== "" || arr.some((x, j) => j > idx && x !== "")
    );
    const optionsEn = [get("optionA_En"), get("optionB_En"), get("optionC_En"), get("optionD_En")].filter(
      (v, idx, arr) => v !== "" || arr.some((x, j) => j > idx && x !== "")
    );
    const correctRaw = Number(get("correctIndex"));
    const q: McqQuestion = {
      id: slugifyId(get("id") || `q_${Date.now().toString(36)}_${i}`, "q"),
      orderIndex: startOrderIndex + i - 1,
      questionHi: get("questionHi"),
      questionEn: get("questionEn"),
      optionsHi,
      optionsEn,
      correctIndex: Number.isFinite(correctRaw) ? Math.trunc(correctRaw) : -1,
      explanationHi: get("explanationHi"),
      explanationEn: get("explanationEn"),
      subjectTag: get("subjectTag"),
    };
    rows.push(validateQuestion(q, i));
  }
  return rows;
}

/**
 * Escapes a single CSV value per RFC-4180 and neutralizes spreadsheet formula injection
 * (=, +, -, @, tab, CR) so exported Orders/Students CSVs open safely in Excel and Sheets.
 */
export function toSafeCsvCell(value: unknown): string {
  const raw = value == null ? "" : String(value);
  const neutralized = /^[=+\-@\t\r]/.test(raw) ? `'${raw}` : raw;
  return `"${neutralized.replace(/"/g, '""')}"`;
}

export function exportRowsToCsv(
  filename: string,
  headers: string[],
  rows: Array<Array<unknown>>
) {
  const headerLine = headers.map(toSafeCsvCell).join(",");
  const bodyLines = rows.map((row) => row.map(toSafeCsvCell).join(","));
  const csv = [headerLine, ...bodyLines].join("\r\n");
  downloadTextFile(filename, `\uFEFF${csv}`, "text/csv;charset=utf-8");
}

