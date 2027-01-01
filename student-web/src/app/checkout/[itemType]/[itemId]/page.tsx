"use client";

import React, { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { QRCodeSVG } from "qrcode.react";
import {
  ArrowLeft,
  CheckCircle2,
  Clock,
  Copy,
  CreditCard,
  QrCode,
  ShieldCheck,
  Tag,
} from "lucide-react";
import {
  addDoc,
  collection,
  doc,
  getDoc,
  serverTimestamp,
} from "firebase/firestore";
import { getClientDb } from "@/lib/firebase";
import { useApp } from "@/lib/store";
import type {
  BatchItem,
  CouponItem,
  PaymentConfig,
  ReferralConfig,
  StandaloneNote,
} from "@/lib/types";
import {
  buildUpiUri,
  formatExamTimer,
  formatInr,
  generateOrderCode,
  isSafeHttpUrl,
} from "@/lib/utils";
import { Badge, Button, Card, EmptyState, Input } from "@/components/ui";
import { resolveBatchArtwork } from "@/lib/androidParity";

declare global {
  interface Window {
    Razorpay?: new (options: Record<string, unknown>) => { open: () => void };
  }
}

function loadRazorpayScript(): Promise<boolean> {
  return new Promise((resolve) => {
    if (typeof window === "undefined") return resolve(false);
    if (window.Razorpay) return resolve(true);
    const script = document.createElement("script");
    script.src = "https://checkout.razorpay.com/v1/checkout.js";
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });
}

export default function CheckoutPage() {
  const params = useParams<{ itemType: string; itemId: string }>();
  const router = useRouter();
  const { user, profile, openAuthModal, toast } = useApp();

  const itemType = params?.itemType === "NOTE" ? "NOTE" : "COURSE";
  const itemId = params?.itemId || "";

  const [itemTitle, setItemTitle] = useState("");
  const [bannerUrl, setBannerUrl] = useState("");
  const [mrpInr, setMrpInr] = useState(0);
  const [salePriceInr, setSalePriceInr] = useState(0);
  const [payConfig, setPayConfig] = useState<PaymentConfig | null>(null);
  const [loading, setLoading] = useState(true);

  const [couponInput, setCouponInput] = useState("");
  const [appliedCode, setAppliedCode] = useState("");
  const [discountInr, setDiscountInr] = useState(0);
  const [couponBusy, setCouponBusy] = useState(false);

  const [method, setMethod] = useState<"UPI_MANUAL" | "RAZORPAY">("UPI_MANUAL");
  const [utrInput, setUtrInput] = useState("");
  const [orderCode] = useState(() => generateOrderCode());
  const [timerSec, setTimerSec] = useState(300);
  const [submitting, setSubmitting] = useState(false);
  const [successOrderId, setSuccessOrderId] = useState<string | null>(null);
  const [successMode, setSuccessMode] = useState<"MANUAL" | "INSTANT">("MANUAL");

  useEffect(() => {
    const db = getClientDb();
    if (!db || !itemId) {
      setLoading(false);
      return;
    }

    const load = async () => {
      setLoading(true);
      try {
        const colName = itemType === "NOTE" ? "standaloneNotes" : "batches";
        const itemSnap = await getDoc(doc(db, colName, itemId));
        if (itemSnap.exists()) {
          if (itemType === "NOTE") {
            const n = itemSnap.data() as StandaloneNote;
            setItemTitle(n.title || itemId);
            setBannerUrl(
              n.coverUrl && isSafeHttpUrl(n.coverUrl) ? n.coverUrl : "/images/notes-bundle.jpg"
            );
            setMrpInr(Math.round(Number(n.mrpInr) || 0));
            setSalePriceInr(Math.round(Number(n.priceInr) || 0));
          } else {
            const b = itemSnap.data() as BatchItem;
            setItemTitle(b.title || itemId);
            setBannerUrl(resolveBatchArtwork(b));
            setMrpInr(Math.round(Number(b.mrpInr) || 0));
            setSalePriceInr(Math.round(Number(b.salePriceInr) || 0));
          }
        }
        if (user) {
          const cfgSnap = await getDoc(doc(db, "payment_config", "main"));
          if (cfgSnap.exists()) {
            const cfg = cfgSnap.data() as PaymentConfig;
            setPayConfig(cfg);
            setTimerSec(Math.max(60, Number(cfg.timerSeconds) || 300));
            if (cfg.razorpayEnabled && isSafeHttpUrl(cfg.backendBaseUrl)) {
              setMethod("RAZORPAY");
            }
          }
        }
      } catch (err) {
        toast(err instanceof Error ? err.message : "Failed to load checkout", "error");
      } finally {
        setLoading(false);
      }
    };

    void load();
  }, [itemId, itemType, user, toast]);

  useEffect(() => {
    if (successOrderId || method !== "UPI_MANUAL") return;
    const t = window.setInterval(() => setTimerSec((s) => (s > 0 ? s - 1 : 0)), 1000);
    return () => window.clearInterval(t);
  }, [method, successOrderId]);

  const finalAmountInr = Math.max(0, salePriceInr - discountInr);

  const upiUri = useMemo(() => {
    if (!payConfig?.upiId) return "";
    return buildUpiUri({
      upiId: payConfig.upiId,
      merchantName: payConfig.merchantName || "DevSam Academy",
      amountInr: finalAmountInr,
      note: `${orderCode} ${itemTitle}`.slice(0, 50),
      ref: orderCode,
    });
  }, [payConfig, finalAmountInr, orderCode, itemTitle]);

  const handleApplyCoupon = async () => {
    if (!user) {
      openAuthModal("Sign in to apply coupon or referral codes.");
      return;
    }
    const clean = couponInput.trim().toUpperCase();
    if (!clean) return;
    const db = getClientDb();
    if (!db) return;

    setCouponBusy(true);
    try {
      const cSnap = await getDoc(doc(db, "coupons", clean));
      if (cSnap.exists()) {
        const c = cSnap.data() as CouponItem;
        if (!c.isActive) throw new Error("This coupon is inactive.");
        if (salePriceInr < (Number(c.minOrderInr) || 0)) {
          throw new Error(`Minimum order ₹${c.minOrderInr} required.`);
        }
        const pct = Math.floor((salePriceInr * (Number(c.discountPercent) || 0)) / 100);
        const disc = Math.min(salePriceInr, Math.max(pct, Number(c.flatDiscountInr) || 0));
        setDiscountInr(Math.round(disc));
        setAppliedCode(clean);
        toast(`Coupon ${clean} applied! Saved ${formatInr(disc)}`);
        return;
      }

      const [refCfgSnap, refSnap] = await Promise.all([
        getDoc(doc(db, "referral_config", "main")),
        getDoc(doc(db, "referrals", clean)),
      ]);
      const cfg = refCfgSnap.exists() ? (refCfgSnap.data() as ReferralConfig) : null;
      if (cfg?.isEnabled && salePriceInr >= (Number(cfg.minOrderInr) || 0)) {
        const isPromo = cfg.promoCode && clean === cfg.promoCode.toUpperCase();
        const isValidFriend = refSnap.exists() && refSnap.data()?.ownerUserId !== user.uid;
        if (isPromo || isValidFriend) {
          const raw = Math.floor((salePriceInr * (Number(cfg.discountPercent) || 0)) / 100);
          const cap = Number(cfg.maxDiscountInr) || 0;
          const disc = Math.min(salePriceInr, cap > 0 ? Math.min(raw, cap) : raw);
          setDiscountInr(Math.round(disc));
          setAppliedCode(clean);
          toast(`Referral ${clean} applied! Saved ${formatInr(disc)}`);
          return;
        }
      }
      throw new Error("Invalid or expired coupon / referral code.");
    } catch (err) {
      setAppliedCode("");
      setDiscountInr(0);
      toast(err instanceof Error ? err.message : "Could not apply code", "error");
    } finally {
      setCouponBusy(false);
    }
  };

  const handleManualUpiSubmit = async () => {
    if (!user) {
      openAuthModal();
      return;
    }
    const cleanUtr = utrInput.trim();
    if (!/^[a-zA-Z0-9_-]{6,40}$/.test(cleanUtr)) {
      toast("Enter a valid 6–40 character UTR / Transaction ID (letters & digits).", "error");
      return;
    }
    const db = getClientDb();
    if (!db) return;

    setSubmitting(true);
    try {
      const ref = await addDoc(collection(db, "orders"), {
        userId: user.uid,
        userName: (profile?.displayName || user.displayName || "Student").slice(0, 100),
        userEmail: (user.email || "student@devsamacademy.in").slice(0, 120),
        itemId,
        itemType,
        itemTitle: itemTitle.slice(0, 160),
        mrpInr: Math.max(0, Math.round(mrpInr)),
        salePriceInr: Math.max(0, Math.round(salePriceInr)),
        discountInr: Math.max(0, Math.round(discountInr)),
        finalAmountInr: Math.max(0, Math.round(finalAmountInr)),
        couponCode: appliedCode || "",
        orderCode,
        batchBannerUrl: isSafeHttpUrl(bannerUrl) ? bannerUrl.slice(0, 500) : null,
        upiIdUsed: payConfig?.upiId || null,
        paymentNote: `${orderCode} ${itemTitle}`.slice(0, 200),
        paymentMethod: "UPI_MANUAL",
        utrNumber: cleanUtr,
        status: "PENDING_VERIFICATION",
        createdAt: serverTimestamp(),
      });
      setSuccessOrderId(ref.id);
      setSuccessMode("MANUAL");
      toast("Order submitted! We will verify your UTR and unlock access shortly.");
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to submit order", "error");
    } finally {
      setSubmitting(false);
    }
  };

  const handleRazorpayPay = async () => {
    if (!user) {
      openAuthModal();
      return;
    }
    const backendUrl = (payConfig?.backendBaseUrl || "").replace(/\/+$/, "");
    if (!isSafeHttpUrl(backendUrl)) {
      toast("Razorpay backend is not configured yet. Please use Manual UPI QR.", "error");
      return;
    }

    setSubmitting(true);
    try {
      const loaded = await loadRazorpayScript();
      if (!loaded || !window.Razorpay) {
        throw new Error("Could not load Razorpay checkout SDK.");
      }
      const idToken = await user.getIdToken();
      const createRes = await fetch(`${backendUrl}/razorpay/create-order`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${idToken}`,
        },
        body: JSON.stringify({
          itemId,
          itemType,
          couponCode: appliedCode || "",
          orderCode,
        }),
      });
      const orderPayload = await createRes.json();
      if (!createRes.ok) {
        throw new Error(orderPayload?.error || "Failed to initialize Razorpay order.");
      }

      const rzp = new window.Razorpay({
        key: orderPayload.keyId,
        amount: orderPayload.amountPaise,
        currency: orderPayload.currency || "INR",
        name: payConfig?.merchantName || "DevSam Academy",
        description: itemTitle,
        order_id: orderPayload.razorpayOrderId,
        prefill: {
          name: profile?.displayName || user.displayName || "",
          email: user.email || "",
        },
        theme: { color: "#4F46E5" },
        handler: async (response: {
          razorpay_order_id: string;
          razorpay_payment_id: string;
          razorpay_signature: string;
        }) => {
          try {
            const verifyRes = await fetch(`${backendUrl}/razorpay/verify-and-unlock`, {
              method: "POST",
              headers: {
                "Content-Type": "application/json",
                Authorization: `Bearer ${idToken}`,
              },
              body: JSON.stringify({
                firestoreOrderId: orderPayload.firestoreOrderId,
                razorpayOrderId: response.razorpay_order_id,
                razorpayPaymentId: response.razorpay_payment_id,
                razorpaySignature: response.razorpay_signature,
              }),
            });
            const verifyData = await verifyRes.json();
            if (!verifyRes.ok) throw new Error(verifyData?.error || "Verification failed.");
            setSuccessOrderId(orderPayload.firestoreOrderId);
            setSuccessMode("INSTANT");
            toast("Payment verified! Access unlocked immediately.");
          } catch (err) {
            toast(
              err instanceof Error ? err.message : "Payment verification error",
              "error"
            );
          } finally {
            setSubmitting(false);
          }
        },
        modal: {
          ondismiss: () => setSubmitting(false),
        },
      });
      rzp.open();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Razorpay checkout failed", "error");
      setSubmitting(false);
    }
  };

  if (!user) {
    return (
      <div className="max-w-lg mx-auto py-16">
        <EmptyState
          icon={<ShieldCheck className="w-6 h-6" />}
          title="Sign in to checkout"
          description="Sign in with your Google account so your purchase unlocks instantly across Android and web."
          action={
            <Button variant="dark" onClick={() => openAuthModal()}>
              Sign in with Google
            </Button>
          }
        />
      </div>
    );
  }

  if (loading) {
    return <Card className="py-16 text-center text-sm text-muted">Preparing checkout…</Card>;
  }

  if (successOrderId) {
    return (
      <Card className="max-w-lg mx-auto text-center space-y-4 py-10 animate-fade-up">
        <div className="w-16 h-16 rounded-full bg-success-soft text-success flex items-center justify-center mx-auto">
          <CheckCircle2 className="w-9 h-9" />
        </div>
        <h1 className="text-2xl font-extrabold text-ink">
          {successMode === "INSTANT" ? "Enrollment Unlocked!" : "Payment Submitted!"}
        </h1>
        <p className="text-sm text-slate max-w-sm mx-auto">
          {successMode === "INSTANT"
            ? `"${itemTitle}" is now active on both your Android app and website.`
            : `Order ${orderCode} (UTR verified soon) has been saved. Once approved, "${itemTitle}" will unlock automatically.`}
        </p>
        <div className="flex flex-wrap justify-center gap-2 pt-2">
          <Button
            variant="primary"
            onClick={() =>
              router.push(itemType === "NOTE" ? `/notes/${itemId}` : `/classroom/${itemId}`)
            }
          >
            {successMode === "INSTANT" ? "Start Learning →" : "Open Classroom"}
          </Button>
          <Link href="/profile">
            <Button variant="secondary">View Order Status</Button>
          </Link>
        </div>
      </Card>
    );
  }

  const razorpayAvailable = Boolean(
    payConfig?.razorpayEnabled && isSafeHttpUrl(payConfig?.backendBaseUrl)
  );

  return (
    <div className="max-w-5xl mx-auto space-y-6 animate-fade-up">
      <Link
        href={itemType === "NOTE" ? `/notes/${itemId}` : `/batches/${itemId}`}
        className="inline-flex items-center gap-1.5 text-sm font-bold text-slate hover:text-ink"
      >
        <ArrowLeft className="w-4 h-4" /> Back
      </Link>

      <h1 className="text-2xl sm:text-3xl font-extrabold text-ink">Secure Checkout</h1>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Left: Payment Methods */}
        <div className="lg:col-span-7 space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <button
              onClick={() => setMethod("UPI_MANUAL")}
              className={`p-4 rounded-card border text-left flex items-center gap-3 transition ${
                method === "UPI_MANUAL"
                  ? "border-brand bg-brand-soft/60"
                  : "border-border-strong bg-card hover:bg-well"
              }`}
            >
              <QrCode className="w-5 h-5 text-brand shrink-0" />
              <div>
                <p className="text-sm font-extrabold text-ink">UPI QR + UTR</p>
                <p className="text-[11px] text-muted">PhonePe, GPay, Paytm</p>
              </div>
            </button>

            <button
              onClick={() => setMethod("RAZORPAY")}
              disabled={!razorpayAvailable}
              className={`p-4 rounded-card border text-left flex items-center gap-3 transition disabled:opacity-50 disabled:cursor-not-allowed ${
                method === "RAZORPAY"
                  ? "border-brand bg-brand-soft/60"
                  : "border-border-strong bg-card hover:bg-well"
              }`}
            >
              <CreditCard className="w-5 h-5 text-success shrink-0" />
              <div>
                <p className="text-sm font-extrabold text-ink">Razorpay Instant</p>
                <p className="text-[11px] text-muted">
                  {razorpayAvailable ? "UPI, Cards, Netbanking" : "Currently unavailable"}
                </p>
              </div>
            </button>
          </div>

          {method === "UPI_MANUAL" ? (
            <Card className="space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="text-base font-extrabold text-ink">Scan & Pay via UPI</h2>
                <Badge tone={timerSec < 60 ? "danger" : "warning"}>
                  <Clock className="w-3 h-3" /> {formatExamTimer(timerSec)}
                </Badge>
              </div>

              {upiUri ? (
                <div className="flex flex-col sm:flex-row items-center gap-5 p-4 rounded-card bg-canvas border border-border">
                  <div className="p-3 bg-white rounded-xl border border-border-strong shrink-0">
                    <QRCodeSVG value={upiUri} size={156} />
                  </div>
                  <div className="space-y-2 text-center sm:text-left min-w-0 flex-1">
                    <p className="text-xs font-bold text-muted uppercase">Merchant UPI ID</p>
                    <div className="flex items-center justify-center sm:justify-start gap-2 flex-wrap">
                      <p className="text-sm font-mono font-extrabold text-ink break-all">
                        {payConfig?.upiId}
                      </p>
                      <button
                        type="button"
                        onClick={() => {
                          navigator.clipboard?.writeText(payConfig?.upiId || "");
                          toast("UPI ID copied!");
                        }}
                        className="inline-flex items-center gap-1 text-xs font-extrabold text-brand hover:underline"
                      >
                        <Copy className="w-3.5 h-3.5" /> Copy
                      </button>
                    </div>
                    <p className="text-xs text-slate">
                      Pay exact amount <strong className="text-ink">{formatInr(finalAmountInr)}</strong>{" "}
                      with order code{" "}
                      <button
                        type="button"
                        onClick={() => {
                          navigator.clipboard?.writeText(orderCode);
                          toast(`Copied ${orderCode}`);
                        }}
                        className="font-mono font-extrabold text-brand hover:underline"
                      >
                        {orderCode}
                      </button>
                      .
                    </p>
                    <a
                      href={upiUri}
                      className="inline-flex sm:hidden items-center justify-center h-9 px-4 rounded-lg bg-brand text-white text-xs font-bold"
                    >
                      Open UPI App
                    </a>
                  </div>
                </div>
              ) : (
                <div className="p-4 rounded-card bg-warning-soft text-warning text-xs font-semibold">
                  Merchant UPI ID has not been configured in Admin Settings yet.
                </div>
              )}

              <div className="space-y-2 pt-2">
                <label className="text-xs font-extrabold text-slate">
                  Enter 12-Digit UTR / Transaction Reference Number *
                </label>
                <Input
                  value={utrInput}
                  onChange={(e) => setUtrInput(e.target.value)}
                  placeholder="e.g. 412345678901"
                  className="font-mono"
                />
                <Button
                  variant="primary"
                  size="lg"
                  className="w-full"
                  loading={submitting}
                  onClick={() => void handleManualUpiSubmit()}
                >
                  Submit Payment Proof
                </Button>
              </div>
            </Card>
          ) : (
            <Card className="space-y-4">
              <h2 className="text-base font-extrabold text-ink">Instant Razorpay Checkout</h2>
              <p className="text-sm text-slate">
                Pay securely with UPI, Debit/Credit Card, or Netbanking. Your enrollment unlocks
                immediately upon server-verified capture.
              </p>
              <Button
                variant="success"
                size="lg"
                className="w-full"
                loading={submitting}
                onClick={() => void handleRazorpayPay()}
              >
                Pay {formatInr(finalAmountInr)} Securely
              </Button>
            </Card>
          )}
        </div>

        {/* Right: Order Summary + Coupon */}
        <Card className="lg:col-span-5 space-y-4">
          <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
            Order Summary
          </p>
          <div className="flex items-start gap-3">
            {bannerUrl && (
              <img
                src={bannerUrl}
                alt={itemTitle}
                className="w-16 h-16 rounded-lg object-cover border border-border shrink-0 bg-well"
              />
            )}
            <div className="min-w-0">
              <Badge tone="neutral">{itemType}</Badge>
              <h3 className="text-sm font-extrabold text-ink mt-1 line-clamp-2">{itemTitle}</h3>
            </div>
          </div>

          <div className="flex gap-2 pt-2 border-t border-border">
            <div className="relative flex-1">
              <Tag className="w-4 h-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
              <Input
                value={couponInput}
                onChange={(e) => setCouponInput(e.target.value.toUpperCase())}
                placeholder="Coupon or Referral code"
                className="pl-9 font-mono uppercase"
              />
            </div>
            <Button
              variant="secondary"
              loading={couponBusy}
              onClick={() => void handleApplyCoupon()}
            >
              Apply
            </Button>
          </div>
          {appliedCode && (
            <p className="text-xs font-extrabold text-success">
              Applied {appliedCode} — saved {formatInr(discountInr)}!
            </p>
          )}

          <div className="space-y-2 pt-2 border-t border-border text-sm tabular-nums">
            <div className="flex justify-between text-slate">
              <span>MRP</span>
              <span className="line-through">{formatInr(mrpInr)}</span>
            </div>
            <div className="flex justify-between text-slate">
              <span>Offer Price</span>
              <span className="font-bold text-ink">{formatInr(salePriceInr)}</span>
            </div>
            {discountInr > 0 && (
              <div className="flex justify-between text-success font-bold">
                <span>Coupon Discount</span>
                <span>- {formatInr(discountInr)}</span>
              </div>
            )}
            <div className="flex justify-between pt-2 border-t border-border text-lg font-extrabold text-ink">
              <span>Total Payable</span>
              <span>{formatInr(finalAmountInr)}</span>
            </div>
          </div>
        </Card>
      </div>
    </div>
  );
}
