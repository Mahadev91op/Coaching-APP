/**
 * DevSam Academy — Secure Razorpay Server Verification Backend (Node.js / Express)
 *
 * Host on Render, Railway, Cloud Run, or Firebase Cloud Functions.
 * Keeps RAZORPAY_KEY_SECRET and RAZORPAY_WEBHOOK_SECRET strictly on the server.
 * Atomically approves orders AND unlocks users/{uid}/enrollments/{itemId} on verified capture.
 */
import crypto from "node:crypto";
import express from "express";
import Razorpay from "razorpay";
import { initializeApp, cert, applicationDefault, getApps } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

const app = express();

// Minimal CORS support so health checks & admin dashboards can verify status cleanly
app.use((req, res, next) => {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type,Authorization,X-Razorpay-Signature");
  if (req.method === "OPTIONS") return res.status(204).end();
  return next();
});

// Raw body needed for webhook HMAC verification
app.use(["/razorpay/webhook", "/api/razorpay/webhook"], express.raw({ type: "application/json" }));
app.use(express.json({ limit: "256kb" }));

const DEFAULT_DATABASE_ID = "ai-studio-android-apexhub-74167615-d9bf-4f21-b27a-48fea99ba50c";
const firestoreDatabaseId = String(process.env.FIRESTORE_DATABASE_ID || DEFAULT_DATABASE_ID).trim();

const serviceAccountRaw = String(process.env.FIREBASE_SERVICE_ACCOUNT_JSON || "").trim();
const firebaseApp =
  getApps()[0] ||
  (serviceAccountRaw
    ? initializeApp({ credential: cert(JSON.parse(serviceAccountRaw)) })
    : initializeApp({ credential: applicationDefault() }));

// Official firebase-admin v12 named-database initializer (avoids Firestore already-initialized errors)
const db =
  firestoreDatabaseId && firestoreDatabaseId !== "(default)"
    ? getFirestore(firebaseApp, firestoreDatabaseId)
    : getFirestore(firebaseApp);

const authAdmin = getAuth(firebaseApp);

let cachedCreds = { keyId: "", keySecret: "", webhookSecret: "", fetchedAt: 0 };

function safeHexEquals(expectedHex, providedHex) {
  const expected = String(expectedHex || "").trim();
  const provided = String(providedHex || "").trim();
  if (!expected || !provided || expected.length !== provided.length) return false;
  try {
    return crypto.timingSafeEqual(Buffer.from(expected, "hex"), Buffer.from(provided, "hex"));
  } catch {
    return false;
  }
}

async function getRazorpayCredentials() {
  const now = Date.now();
  if (cachedCreds.keyId && cachedCreds.keySecret && now - cachedCreds.fetchedAt < 60_000) {
    return cachedCreds;
  }
  let vaultData = {};
  try {
    const secretSnap = await db.collection("admin_secrets").doc("razorpay").get();
    if (secretSnap.exists) {
      vaultData = secretSnap.data() || {};
    }
  } catch (err) {
    console.warn("Could not read admin_secrets/razorpay, falling back to env vars:", err.message);
  }
  const keyId = String(vaultData.keyId || process.env.RAZORPAY_KEY_ID || "").trim();
  const keySecret = String(vaultData.keySecret || process.env.RAZORPAY_KEY_SECRET || "").trim();
  const webhookSecret = String(vaultData.webhookSecret || process.env.RAZORPAY_WEBHOOK_SECRET || "").trim();
  cachedCreds = { keyId, keySecret, webhookSecret, fetchedAt: now };
  return cachedCreds;
}

async function getRazorpayClient() {
  const creds = await getRazorpayCredentials();
  if (!creds.keyId || !creds.keySecret) {
    throw new Error("Razorpay credentials are not configured on the server.");
  }
  return {
    creds,
    client: new Razorpay({ key_id: creds.keyId, key_secret: creds.keySecret }),
  };
}

async function requireAuth(req, res, next) {
  const header = req.headers.authorization || "";
  if (!header.startsWith("Bearer ")) {
    return res.status(401).json({ error: "Missing Firebase ID token." });
  }
  try {
    req.user = await authAdmin.verifyIdToken(header.slice(7));
    return next();
  } catch {
    return res.status(401).json({ error: "Invalid or expired sign-in session." });
  }
}

async function computeAuthoritativePricing(uid, itemId, itemType, couponCode) {
  const cleanItemId = String(itemId || "").trim();
  if (!cleanItemId || cleanItemId.length > 128) {
    throw new Error("Invalid item ID.");
  }
  const collection = itemType === "NOTE" ? "standaloneNotes" : "batches";
  const snap = await db.collection(collection).doc(cleanItemId).get();
  if (!snap.exists) {
    throw new Error(`Item '${cleanItemId}' not found in Firestore collection '${collection}'.`);
  }
  const item = snap.data();
  const salePriceInr = Number(itemType === "NOTE" ? item.priceInr : item.salePriceInr) || 0;
  const mrpInr = Number(item.mrpInr) || salePriceInr;
  let discountInr = 0;
  let appliedCode = null;

  const cleanCode = String(couponCode || "").trim().toUpperCase();
  if (cleanCode) {
    const couponSnap = await db.collection("coupons").doc(cleanCode).get();
    if (couponSnap.exists && couponSnap.data().isActive) {
      const c = couponSnap.data();
      if (salePriceInr >= (Number(c.minOrderInr) || 0)) {
        const pct = Math.floor((salePriceInr * (Number(c.discountPercent) || 0)) / 100);
        discountInr = Math.min(salePriceInr, Math.max(pct, Number(c.flatDiscountInr) || 0));
        appliedCode = cleanCode;
      }
    } else {
      const [refConfigSnap, refSnap] = await Promise.all([
        db.collection("referral_config").doc("main").get(),
        db.collection("referrals").doc(cleanCode).get(),
      ]);
      const cfg = refConfigSnap.exists ? refConfigSnap.data() : { isEnabled: false };
      if (cfg.isEnabled && salePriceInr >= (Number(cfg.minOrderInr) || 0)) {
        const isPromoCode = cfg.promoCode && cleanCode === String(cfg.promoCode).trim().toUpperCase();
        const isValidFriendRef = refSnap.exists && refSnap.data().ownerUserId !== uid;
        if (isPromoCode || isValidFriendRef) {
          const pct = Math.min(90, Math.max(0, Number(cfg.discountPercent) || 0));
          const raw = Math.floor((salePriceInr * pct) / 100);
          const cap = Number(cfg.maxDiscountInr) || 0;
          discountInr = Math.min(salePriceInr, cap > 0 ? Math.min(raw, cap) : raw);
          appliedCode = cleanCode;
        }
      }
    }
  }

  return {
    title: String(item.title || "Course"),
    mrpInr,
    salePriceInr,
    discountInr,
    finalAmountInr: Math.max(0, salePriceInr - discountInr),
    appliedCode,
  };
}

async function atomicUnlockOrder(orderRef, orderData, paymentId, signatureVerified) {
  const batch = db.batch();
  const now = FieldValue.serverTimestamp();
  batch.update(orderRef, {
    status: "APPROVED",
    paymentStatus: "VERIFIED",
    razorpayPaymentId: paymentId,
    utrNumber: paymentId,
    verifiedAt: now,
    signatureVerified: Boolean(signatureVerified),
  });

  const enrollmentRef = db
    .collection("users")
    .doc(orderData.userId)
    .collection("enrollments")
    .doc(orderData.itemId);

  batch.set(
    enrollmentRef,
    {
      itemId: orderData.itemId,
      itemType: orderData.itemType === "NOTE" ? "NOTE" : "COURSE",
      title: String(orderData.itemTitle || "").slice(0, 160),
      completedLessonIds: [],
      completedDppIds: [],
      progressPercent: 0,
      enrolledAt: now,
      updatedAt: now,
    },
    { merge: true }
  );

  if (orderData.couponCode) {
    const refDoc = db.collection("referrals").doc(orderData.couponCode);
    const refSnap = await refDoc.get();
    if (refSnap.exists) {
      batch.update(refDoc, { usageCount: FieldValue.increment(1) });
    }
  }

  await batch.commit();
}

app.get("/", (_req, res) => {
  res.json({
    ok: true,
    service: "devsam-razorpay-backend",
    health: "/health",
  });
});

app.get(["/health", "/api/health"], async (_req, res) => {
  try {
    const creds = await getRazorpayCredentials();
    return res.json({
      ok: true,
      service: "devsam-razorpay-backend",
      databaseBound: Boolean(firestoreDatabaseId),
      credentialsReady: Boolean(creds.keyId && creds.keySecret),
      webhookReady: Boolean(creds.webhookSecret),
      timestamp: new Date().toISOString(),
    });
  } catch (err) {
    return res.status(503).json({
      ok: false,
      service: "devsam-razorpay-backend",
      error: "Backend credentials check failed.",
    });
  }
});

app.post(["/razorpay/create-order", "/api/razorpay/create-order"], requireAuth, async (req, res) => {
  try {
    const { itemId, itemType, couponCode, orderCode } = req.body || {};
    const { creds, client } = await getRazorpayClient();
    const pricing = await computeAuthoritativePricing(req.user.uid, itemId, itemType, couponCode);
    const amountPaise = Math.round(pricing.finalAmountInr * 100);
    if (amountPaise < 100) {
      return res.status(400).json({ error: "Minimum payable amount for Razorpay is ₹1." });
    }

    const rzpOrder = await client.orders.create({
      amount: amountPaise,
      currency: "INR",
      receipt: String(orderCode || `DSA-${Date.now()}`).slice(0, 40),
      notes: { uid: req.user.uid, itemId: String(itemId), itemType: itemType === "NOTE" ? "NOTE" : "COURSE" },
    });

    const orderRef = db.collection("orders").doc();
    await orderRef.set({
      userId: req.user.uid,
      userName: String(req.user.name || "Student").slice(0, 100),
      userEmail: String(req.user.email || "student@devsamacademy.in").slice(0, 120),
      itemId: String(itemId),
      itemType: itemType === "NOTE" ? "NOTE" : "COURSE",
      itemTitle: pricing.title.slice(0, 160),
      mrpInr: pricing.mrpInr,
      salePriceInr: pricing.salePriceInr,
      discountInr: pricing.discountInr,
      finalAmountInr: pricing.finalAmountInr,
      couponCode: pricing.appliedCode,
      orderCode: String(orderCode || "").slice(0, 32),
      paymentMethod: "RAZORPAY",
      razorpayOrderId: rzpOrder.id,
      paymentStatus: "PAYMENT_PENDING",
      utrNumber: rzpOrder.id,
      status: "PAYMENT_PENDING",
      createdAt: FieldValue.serverTimestamp(),
    });

    return res.json({
      razorpayOrderId: rzpOrder.id,
      amountPaise,
      currency: "INR",
      keyId: creds.keyId,
      firestoreOrderId: orderRef.id,
      discountInr: pricing.discountInr,
      finalAmountInr: pricing.finalAmountInr,
    });
  } catch (err) {
    return res.status(400).json({ error: err.message || "Failed to create Razorpay order." });
  }
});

app.post(["/razorpay/verify-and-unlock", "/api/razorpay/verify-and-unlock"], requireAuth, async (req, res) => {
  try {
    const { firestoreOrderId, razorpayOrderId, razorpayPaymentId, razorpaySignature } = req.body || {};
    const cleanFsOrderId = String(firestoreOrderId || "").trim();
    const cleanRzpOrderId = String(razorpayOrderId || "").trim();
    const cleanPaymentId = String(razorpayPaymentId || "").trim();
    const cleanSignature = String(razorpaySignature || "").trim();

    if (!cleanFsOrderId || !cleanRzpOrderId || !cleanPaymentId || !cleanSignature) {
      return res.status(400).json({ error: "Incomplete payment verification payload." });
    }

    const creds = await getRazorpayCredentials();
    if (!creds.keySecret) {
      return res.status(503).json({ error: "Server payment secret is not configured." });
    }

    const expected = crypto
      .createHmac("sha256", creds.keySecret)
      .update(`${cleanRzpOrderId}|${cleanPaymentId}`)
      .digest("hex");

    if (!safeHexEquals(expected, cleanSignature)) {
      return res.status(400).json({ error: "Payment signature verification failed." });
    }

    const orderRef = db.collection("orders").doc(cleanFsOrderId);
    const snap = await orderRef.get();
    if (!snap.exists || snap.data().userId !== req.user.uid) {
      return res.status(404).json({ error: "Order record not found." });
    }
    const orderData = snap.data();
    if (orderData.razorpayOrderId && orderData.razorpayOrderId !== cleanRzpOrderId) {
      return res.status(400).json({ error: "Order ID mismatch." });
    }
    if (orderData.status === "APPROVED") {
      return res.json({
        orderId: orderRef.id,
        itemId: orderData.itemId,
        itemType: orderData.itemType,
        status: "APPROVED",
        alreadyUnlocked: true,
      });
    }

    await atomicUnlockOrder(orderRef, orderData, cleanPaymentId, true);
    return res.json({
      orderId: orderRef.id,
      itemId: orderData.itemId,
      itemType: orderData.itemType,
      status: "APPROVED",
      alreadyUnlocked: false,
    });
  } catch (err) {
    return res.status(500).json({ error: err.message || "Could not verify payment." });
  }
});

app.post(["/razorpay/webhook", "/api/razorpay/webhook"], async (req, res) => {
  try {
    const signature = String(req.headers["x-razorpay-signature"] || "").trim();
    const creds = await getRazorpayCredentials();
    if (!creds.webhookSecret) {
      return res.status(503).send("Webhook secret not configured");
    }
    const expected = crypto
      .createHmac("sha256", creds.webhookSecret)
      .update(req.body)
      .digest("hex");
    if (!safeHexEquals(expected, signature)) {
      return res.status(400).send("Invalid webhook signature");
    }

    const event = JSON.parse(req.body.toString("utf8"));
    if (event.event === "payment.captured") {
      const payment = event.payload.payment.entity;
      const snap = await db
        .collection("orders")
        .where("razorpayOrderId", "==", payment.order_id)
        .limit(1)
        .get();
      if (!snap.empty) {
        const doc = snap.docs[0];
        if (doc.data().status !== "APPROVED") {
          await atomicUnlockOrder(doc.ref, doc.data(), payment.id, true);
        }
      }
    }
    return res.json({ ok: true });
  } catch {
    return res.status(500).send("Webhook error");
  }
});

// Clean JSON error handler for malformed payloads
app.use((err, _req, res, _next) => {
  console.error("Unhandled backend error:", err.message);
  return res.status(400).json({ error: "Invalid request payload." });
});

const port = Number(process.env.PORT) || 8080;
app.listen(port, "0.0.0.0", () => {
  console.log(
    JSON.stringify({
      msg: "devsam-razorpay-backend listening",
      port,
      databaseId: firestoreDatabaseId,
      hasServiceAccountJson: Boolean(serviceAccountRaw),
      hasEnvKeyId: Boolean(process.env.RAZORPAY_KEY_ID),
      hasEnvKeySecret: Boolean(process.env.RAZORPAY_KEY_SECRET),
      hasEnvWebhookSecret: Boolean(process.env.RAZORPAY_WEBHOOK_SECRET),
    })
  );
});
