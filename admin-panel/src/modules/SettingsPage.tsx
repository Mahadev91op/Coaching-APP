"use client";

import React, { useEffect, useState } from "react";
import {
  Save,
  ShieldAlert,
  Settings,
  Activity,
  CheckCircle2,
  XCircle,
  AlertTriangle,
} from "lucide-react";
import { doc, getDoc, setDoc } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { PaymentConfig } from "../lib/types";
import { isSafeHttpUrl } from "../lib/utils";
import {
  Badge,
  Button,
  Card,
  Field,
  Input,
  SectionHeader,
  Switch,
} from "../components/ui";

const DEFAULT_CONFIG: PaymentConfig = {
  upiId: "",
  merchantName: "DevSam Academy",
  whatsappNumber: "",
  supportPhone: "",
  timerSeconds: 300,
  enabledMethods: ["UPI_QR", "UPI_INTENT"],
  razorpayKeyId: "",
  backendBaseUrl: "",
  razorpayEnabled: false,
};

const ALL_METHODS = [
  { id: "UPI_QR", label: "UPI QR Code" },
  { id: "UPI_INTENT", label: "UPI App Intent (PhonePe / GPay / Paytm)" },
  { id: "RAZORPAY", label: "Razorpay Checkout" },
];

interface HealthResult {
  ok: boolean;
  service: string;
  databaseBound: boolean;
  credentialsReady: boolean;
  webhookReady: boolean;
  latencyMs: number;
  timestamp: string;
  checkedAt: string;
}

export const SettingsPage: React.FC = () => {
  const { toast } = useAdmin();
  const [config, setConfig] = useState<PaymentConfig>(DEFAULT_CONFIG);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [checkingHealth, setCheckingHealth] = useState(false);
  const [health, setHealth] = useState<HealthResult | null>(null);
  const [healthError, setHealthError] = useState("");

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      try {
        const db = requireDb();
        const snap = await getDoc(doc(db, "payment_config", "main"));
        if (snap.exists()) {
          setConfig({ ...DEFAULT_CONFIG, ...(snap.data() as Partial<PaymentConfig>) });
        }
      } catch (err) {
        toast(err instanceof Error ? err.message : "Failed to load payment_config/main", "error");
      } finally {
        setLoading(false);
      }
    };
    void load();
  }, [toast]);

  const toggleMethod = (id: string) => {
    setConfig((prev) => {
      const exists = prev.enabledMethods.includes(id);
      return {
        ...prev,
        enabledMethods: exists
          ? prev.enabledMethods.filter((m) => m !== id)
          : [...prev.enabledMethods, id],
      };
    });
  };

  const handleSave = async () => {
    if (!isSafeHttpUrl(config.backendBaseUrl)) {
      toast("Backend Base URL must start with http:// or https://.", "error");
      return;
    }
    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(
        doc(db, "payment_config", "main"),
        {
          upiId: config.upiId.trim(),
          merchantName: config.merchantName.trim(),
          whatsappNumber: config.whatsappNumber.trim(),
          supportPhone: config.supportPhone.trim(),
          timerSeconds: Math.max(60, Number(config.timerSeconds) || 300),
          enabledMethods: config.enabledMethods,
          razorpayEnabled: !!config.razorpayEnabled,
          razorpayKeyId: config.razorpayKeyId.trim(),
          backendBaseUrl: config.backendBaseUrl.trim().replace(/\/+$/, ""),
        },
        { merge: true }
      );
      toast("Payment & app settings saved!");
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to save settings", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleCheckHealth = async () => {
    const raw = config.backendBaseUrl.trim().replace(/\/+$/, "");
    if (!raw) {
      setHealth(null);
      setHealthError("Enter your Razorpay Backend Base URL first (e.g. https://your-service.run.app).");
      return;
    }
    if (!isSafeHttpUrl(raw)) {
      setHealth(null);
      setHealthError("Backend Base URL must start with http:// or https://.");
      return;
    }

    setCheckingHealth(true);
    setHealthError("");
    const controller = new AbortController();
    const timeoutId = window.setTimeout(() => controller.abort(), 6000);
    const started = performance.now();

    try {
      const res = await fetch(`${raw}/health`, {
        method: "GET",
        headers: { Accept: "application/json" },
        signal: controller.signal,
      });
      const latencyMs = Math.round(performance.now() - started);
      if (!res.ok) {
        throw new Error(`Server returned HTTP ${res.status} (${res.statusText || "error"}).`);
      }
      const data = (await res.json()) as Partial<HealthResult>;
      setHealth({
        ok: Boolean(data.ok),
        service: typeof data.service === "string" ? data.service : "razorpay-backend",
        databaseBound: Boolean(data.databaseBound),
        credentialsReady: Boolean(data.credentialsReady),
        webhookReady: Boolean(data.webhookReady),
        latencyMs,
        timestamp: typeof data.timestamp === "string" ? data.timestamp : "",
        checkedAt: new Date().toLocaleTimeString("en-IN"),
      });
      toast(data.ok ? `Backend online (${latencyMs} ms)` : "Backend responded with degraded status", data.ok ? "success" : "info");
    } catch (err) {
      setHealth(null);
      if (err instanceof DOMException && err.name === "AbortError") {
        setHealthError("Request timed out after 6 seconds. Verify the server is running and reachable.");
      } else {
        setHealthError(
          `${err instanceof Error ? err.message : "Network error."} Check HTTPS URL and CORS headers on the backend /health endpoint.`
        );
      }
    } finally {
      window.clearTimeout(timeoutId);
      setCheckingHealth(false);
    }
  };

  return (
    <div className="space-y-5 max-w-3xl">
      <SectionHeader
        title="App & Payment Settings"
        subtitle="Configure UPI merchant details, WhatsApp support, checkout timer, and live Razorpay gateway health."
        action={
          <Button variant="primary" onClick={handleSave} loading={saving} disabled={loading}>
            <Save className="w-4 h-4" /> Save Settings
          </Button>
        }
      />

      {loading ? (
        <Card className="py-10 text-center text-sm text-muted">Loading settings…</Card>
      ) : (
        <div className="space-y-4">
          <Card className="space-y-4">
            <div className="flex items-center gap-2.5 pb-2 border-b border-border">
              <Settings className="w-5 h-5 text-brand" />
              <div>
                <h2 className="text-base font-extrabold text-ink">Manual UPI & Support</h2>
                <p className="text-xs text-muted">Saved to payment_config/main</p>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Merchant UPI ID" hint="e.g. devsamacademy@okaxis">
                <Input
                  value={config.upiId}
                  onChange={(e) => setConfig({ ...config, upiId: e.target.value })}
                  className="font-mono"
                />
              </Field>
              <Field label="Merchant Display Name">
                <Input
                  value={config.merchantName}
                  onChange={(e) => setConfig({ ...config, merchantName: e.target.value })}
                />
              </Field>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Field label="WhatsApp Number" hint="Include country code e.g. 9198...">
                <Input
                  value={config.whatsappNumber}
                  onChange={(e) => setConfig({ ...config, whatsappNumber: e.target.value })}
                  className="font-mono"
                />
              </Field>
              <Field label="Support Phone">
                <Input
                  value={config.supportPhone}
                  onChange={(e) => setConfig({ ...config, supportPhone: e.target.value })}
                  className="font-mono"
                />
              </Field>
              <Field label="Checkout Timer (sec)">
                <Input
                  type="number"
                  min={60}
                  value={config.timerSeconds}
                  onChange={(e) => setConfig({ ...config, timerSeconds: Number(e.target.value) })}
                />
              </Field>
            </div>
          </Card>

          <Card className="space-y-4">
            <h2 className="text-base font-extrabold text-ink">Enabled Payment Methods</h2>
            <div className="space-y-3">
              {ALL_METHODS.map((m) => (
                <Switch
                  key={m.id}
                  checked={config.enabledMethods.includes(m.id)}
                  onChange={() => toggleMethod(m.id)}
                  label={m.label}
                />
              ))}
            </div>
          </Card>

          <Card className="space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
              <h2 className="text-base font-extrabold text-ink">Razorpay Public Gateway Config</h2>
              <Button
                variant="secondary"
                size="sm"
                onClick={handleCheckHealth}
                loading={checkingHealth}
              >
                <Activity className="w-4 h-4 text-brand" /> Check Server Health
              </Button>
            </div>

            <Switch
              checked={config.razorpayEnabled}
              onChange={(v) => setConfig({ ...config, razorpayEnabled: v })}
              label="Enable Razorpay Checkout"
              description="Only turn on after the health check below shows all green badges"
            />
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <Field label="Public Razorpay Key ID" hint="Safe publishable key (rzp_live_... or rzp_test_...)">
                <Input
                  value={config.razorpayKeyId}
                  onChange={(e) => setConfig({ ...config, razorpayKeyId: e.target.value })}
                  className="font-mono"
                  placeholder="rzp_live_..."
                />
              </Field>
              <Field label="Backend Base URL" hint="HTTPS server endpoint exposing GET /health">
                <Input
                  value={config.backendBaseUrl}
                  onChange={(e) => setConfig({ ...config, backendBaseUrl: e.target.value })}
                  placeholder="https://..."
                />
              </Field>
            </div>

            {/* Live Health Probe Panel */}
            {health && (
              <div className="rounded-input border border-border-strong bg-canvas p-4 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone={health.ok ? "success" : "danger"}>
                      {health.ok ? "Online" : "Offline"}
                    </Badge>
                    <span className="text-xs font-extrabold text-ink font-mono">
                      {health.service}
                    </span>
                  </div>
                  <span className="text-[11px] font-bold text-muted tabular-nums">
                    {health.latencyMs} ms · Checked {health.checkedAt}
                  </span>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
                  <HealthPill label="Server OK" ok={health.ok} />
                  <HealthPill label="Database Bound" ok={health.databaseBound} />
                  <HealthPill label="Credentials Ready" ok={health.credentialsReady} />
                  <HealthPill label="Webhook Ready" ok={health.webhookReady} />
                </div>
              </div>
            )}

            {healthError && (
              <div className="rounded-input border border-danger/30 bg-danger-soft p-3.5 flex items-start gap-2.5 text-xs text-danger">
                <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
                <p className="font-semibold">{healthError}</p>
              </div>
            )}

            <div className="rounded-input border border-warning/30 bg-warning-soft p-3.5 flex items-start gap-2.5 text-xs text-warning">
              <ShieldAlert className="w-4 h-4 shrink-0 mt-0.5" />
              <p className="font-semibold">
                Never enter Razorpay Key Secrets or private tokens here. Server-only secrets remain strictly locked inside Firestore <code className="font-mono font-bold">admin_secrets</code> (blocked from all browser and app clients).
              </p>
            </div>
          </Card>
        </div>
      )}
    </div>
  );
};

const HealthPill: React.FC<{ label: string; ok: boolean }> = ({ label, ok }) => (
  <div
    className={`flex items-center gap-1.5 rounded-lg border px-2.5 py-2 text-[11px] font-extrabold ${
      ok
        ? "bg-success-soft border-success/25 text-success"
        : "bg-danger-soft border-danger/25 text-danger"
    }`}
  >
    {ok ? (
      <CheckCircle2 className="w-3.5 h-3.5 shrink-0" />
    ) : (
      <XCircle className="w-3.5 h-3.5 shrink-0" />
    )}
    <span className="truncate">{label}</span>
  </div>
);
