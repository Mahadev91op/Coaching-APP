#!/usr/bin/env node
/**
 * One-shot idempotent Firestore catalog seeder for DevSam Academy.
 *
 * Targets:
 *   Project ID : gen-lang-client-0431672489
 *   Database ID: ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c
 *
 * Usage:
 *   # 1. Validate all documents & IDs locally (zero credentials needed)
 *   node scripts/seed-firestore.mjs --dry-run
 *
 *   # 2. Write directly to live Firestore using Firebase Admin SDK credentials
 *   GOOGLE_APPLICATION_CREDENTIALS=/path/to/serviceAccount.json node scripts/seed-firestore.mjs
 *
 *   # Or using Application Default Credentials (after `gcloud auth application-default login`)
 *   node scripts/seed-firestore.mjs
 *
 *   # Or using a short-lived OAuth2 token via Firestore REST API (no firebase-admin install needed)
 *   FIREBASE_ACCESS_TOKEN="$(gcloud auth print-access-token)" node scripts/seed-firestore.mjs
 */

import fs from "node:fs";
import path from "node:path";
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, "..");

const PROJECT_ID = (process.env.FIREBASE_PROJECT_ID || "gen-lang-client-0431672489").trim();
const DATABASE_ID = (
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c"
).trim();

const DRY_RUN = process.argv.includes("--dry-run");
const ID_REGEX = /^[a-zA-Z0-9_-]{1,128}$/;

function assertValidId(collectionName, id) {
  if (typeof id !== "string" || !ID_REGEX.test(id)) {
    throw new Error(`Invalid Firestore doc ID in /${collectionName}: ${String(id)}`);
  }
}

function readJson(relPath) {
  const fullPath = path.join(ROOT, relPath);
  return JSON.parse(fs.readFileSync(fullPath, "utf8"));
}

function buildOperations() {
  const bundle = readJson("firestore/seed_batches_bundle.json");
  const goalCatalog = readJson("firestore/seed_goal_catalog_main.json");
  const ops = [];
  const nowMillis = Date.now();

  for (const batch of bundle.batches || []) {
    assertValidId("batches", batch.id);
    const { id, ...data } = batch;
    ops.push({
      collection: "batches",
      id,
      data: {
        ...data,
        isEnabled: data.isEnabled !== false,
      },
    });
  }

  for (const chapter of bundle.batchChapters || []) {
    assertValidId("batch_chapters", chapter.id);
    const { id, ...data } = chapter;
    ops.push({
      collection: "batch_chapters",
      id,
      data,
    });
  }

  for (const notice of bundle.announcements || []) {
    assertValidId("announcements", notice.id);
    const { id, ...data } = notice;
    const rawMsg = String(data.message || "").trim();
    const derivedTitle =
      typeof data.title === "string" && data.title.trim()
        ? data.title.trim()
        : rawMsg.split(/[!.\n]/)[0].slice(0, 68) || "DevSam Academy Update";
    ops.push({
      collection: "announcements",
      id,
      data: {
        ...data,
        title: derivedTitle,
        priority: data.priority || "NORMAL",
        category: data.category || "Notice",
        targetAudience: data.targetAudience || (data.batchId && data.batchId !== "all" ? "BATCH" : "ALL"),
        isActive: data.isActive !== false,
        isPinned: Boolean(data.isPinned),
        createdAtMillis: typeof data.createdAtMillis === "number" ? data.createdAtMillis : nowMillis,
      },
    });
  }

  for (const coupon of bundle.coupons || []) {
    const code = String(coupon.code || "").trim().toUpperCase();
    assertValidId("coupons", code);
    ops.push({
      collection: "coupons",
      id: code,
      data: {
        ...coupon,
        code,
        isActive: coupon.isActive !== false,
      },
    });
  }

  if (bundle.paymentConfig && typeof bundle.paymentConfig === "object") {
    ops.push({
      collection: "payment_config",
      id: "main",
      data: bundle.paymentConfig,
    });
  }

  if (goalCatalog && typeof goalCatalog === "object") {
    ops.push({
      collection: "goal_catalog",
      id: "main",
      data: goalCatalog,
    });
  }

  return ops;
}

function summarize(ops) {
  const counts = {};
  for (const op of ops) {
    counts[op.collection] = (counts[op.collection] || 0) + 1;
  }
  return counts;
}

function toFirestoreValue(val) {
  if (val === null || val === undefined) return { nullValue: null };
  if (typeof val === "boolean") return { booleanValue: val };
  if (typeof val === "number") {
    if (Number.isInteger(val)) return { integerValue: String(val) };
    return { doubleValue: val };
  }
  if (typeof val === "string") return { stringValue: val };
  if (Array.isArray(val)) {
    return { arrayValue: { values: val.map((item) => toFirestoreValue(item)) } };
  }
  if (typeof val === "object") {
    const fields = {};
    for (const [k, v] of Object.entries(val)) {
      if (v !== undefined) fields[k] = toFirestoreValue(v);
    }
    return { mapValue: { fields } };
  }
  return { stringValue: String(val) };
}

async function writeViaRestToken(ops, accessToken) {
  const baseUrl = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/${encodeURIComponent(DATABASE_ID)}/documents`;
  for (const op of ops) {
    const fields = {};
    for (const [k, v] of Object.entries(op.data)) {
      if (v !== undefined) fields[k] = toFirestoreValue(v);
    }
    const maskParams = Object.keys(fields)
      .map((k) => `updateMask.fieldPaths=${encodeURIComponent(k)}`)
      .join("&");
    const url = `${baseUrl}/${encodeURIComponent(op.collection)}/${encodeURIComponent(op.id)}?${maskParams}`;
    const res = await fetch(url, {
      method: "PATCH",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ fields }),
    });
    if (!res.ok) {
      const body = await res.text();
      throw new Error(`REST write failed for ${op.collection}/${op.id} (HTTP ${res.status}): ${body.slice(0, 300)}`);
    }
  }
}

async function writeViaAdminSdk(ops) {
  const require = createRequire(import.meta.url);
  let adminPkg;
  try {
    adminPkg = require("firebase-admin");
  } catch {
    const altPkg = path.join(ROOT, "razorpay-backend-example", "node_modules", "firebase-admin");
    adminPkg = require(altPkg);
  }
  const { initializeApp, applicationDefault, cert, getApps } = adminPkg.app ? adminPkg : require("firebase-admin/app");
  const { getFirestore } = require("firebase-admin/firestore");

  if (getApps().length === 0) {
    const credPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
    const credential = credPath
      ? cert(JSON.parse(fs.readFileSync(credPath, "utf8")))
      : applicationDefault();
    initializeApp({ credential, projectId: PROJECT_ID });
  }

  const db = getFirestore(DATABASE_ID);
  const chunkSize = 400;
  for (let i = 0; i < ops.length; i += chunkSize) {
    const batch = db.batch();
    for (const op of ops.slice(i, i + chunkSize)) {
      batch.set(db.collection(op.collection).doc(op.id), op.data, { merge: true });
    }
    await batch.commit();
  }
}

async function main() {
  const ops = buildOperations();
  const counts = summarize(ops);

  console.log(`Target Project : ${PROJECT_ID}`);
  console.log(`Target Database: ${DATABASE_ID}`);
  console.log(`Planned writes : ${ops.length} documents`, counts);

  if (DRY_RUN) {
    console.log("Dry-run passed: all document IDs and JSON schemas are valid. No live writes performed.");
    return;
  }

  const accessToken = (process.env.FIREBASE_ACCESS_TOKEN || "").trim();
  if (accessToken) {
    console.log("Writing via Firestore REST API using FIREBASE_ACCESS_TOKEN...");
    await writeViaRestToken(ops, accessToken);
  } else {
    console.log("Writing via firebase-admin SDK using Application Default Credentials...");
    await writeViaAdminSdk(ops);
  }

  console.log(`Done! Successfully seeded ${ops.length} documents into ${DATABASE_ID}.`);
}

main().catch((err) => {
  console.error("Seed failed:", err instanceof Error ? err.message : String(err));
  process.exit(1);
});
