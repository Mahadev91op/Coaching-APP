"use client";

import React from "react";
import { ShieldCheck, Lock, LogOut, Copy, Terminal, Sun, Moon, ExternalLink, AlertTriangle } from "lucide-react";
import { useAdmin } from "../lib/auth";
import { FIRESTORE_DATABASE_ID, missingEnvKeys, SUPER_ADMIN_EMAIL } from "../lib/firebase";
import { Badge, Button, Card } from "./ui";

const FIREBASE_AUTH_SETTINGS_URL =
  "https://console.firebase.google.com/project/gen-lang-client-0431672489/authentication/settings";

export const AuthGate: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const {
    status,
    user,
    authError,
    authErrorCode,
    blockedHostname,
    loginWithGoogle,
    logout,
    isDark,
    toggleTheme,
    toast,
  } = useAdmin();

  if (status === "authorized") {
    return <>{children}</>;
  }

  return (
    <div className="min-h-screen bg-canvas flex flex-col">
      <div className="flex items-center justify-between px-6 py-4 border-b border-border bg-card">
        <div className="flex items-center gap-2.5">
          <img
            src="/images/devsam-logo.png"
            alt="DevSam Academy"
            className="w-9 h-9 rounded-input object-cover border border-border shrink-0"
          />
          <div>
            <p className="text-sm font-extrabold text-ink leading-none">DevSam Academy</p>
            <p className="text-[11px] font-semibold text-muted mt-0.5">Admin CMS Console</p>
          </div>
        </div>
        <Button variant="secondary" size="sm" onClick={toggleTheme} aria-label="Toggle theme">
          {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
          {isDark ? "Light" : "Dark"}
        </Button>
      </div>

      <div className="flex-1 flex items-center justify-center p-6">
        {status === "loading" && (
          <Card className="w-full max-w-md text-center py-10">
            <div className="w-10 h-10 rounded-full border-2 border-brand border-t-transparent animate-spin mx-auto" />
            <p className="text-sm font-bold text-ink mt-4">Verifying admin session…</p>
            <p className="text-xs text-muted mt-1">Connecting to DevSam Academy Firestore</p>
          </Card>
        )}

        {status === "unconfigured" && (
          <Card className="w-full max-w-xl space-y-5">
            <div className="flex items-center gap-3">
              <div className="w-11 h-11 rounded-input bg-warning-soft text-warning flex items-center justify-center">
                <Terminal className="w-5 h-5" />
              </div>
              <div>
                <h1 className="text-xl font-extrabold text-ink">Connect Firebase Web App</h1>
                <p className="text-xs text-muted">
                  Add your public Firebase web config keys in <code className="font-bold">admin-panel/.env.local</code> to go live.
                </p>
              </div>
            </div>

            <div className="rounded-input border border-border bg-well p-4 space-y-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-extrabold uppercase tracking-wider text-slate">
                  Missing environment keys
                </span>
                <button
                  onClick={() => {
                    navigator.clipboard?.writeText(
                      missingEnvKeys.map((k) => `${k}=`).join("\n") +
                        `\nNEXT_PUBLIC_FIRESTORE_DATABASE_ID=${FIRESTORE_DATABASE_ID}\nNEXT_PUBLIC_SUPER_ADMIN_EMAIL=${SUPER_ADMIN_EMAIL}`
                    );
                    toast("Env template copied!");
                  }}
                  className="inline-flex items-center gap-1 text-xs font-bold text-brand hover:underline"
                >
                  <Copy className="w-3.5 h-3.5" /> Copy template
                </button>
              </div>
              <pre className="text-xs text-ink font-mono overflow-x-auto whitespace-pre-wrap">
                {missingEnvKeys.map((k) => `${k}=<your_value>`).join("\n")}
                {"\n"}NEXT_PUBLIC_FIRESTORE_DATABASE_ID={FIRESTORE_DATABASE_ID}
                {"\n"}NEXT_PUBLIC_SUPER_ADMIN_EMAIL={SUPER_ADMIN_EMAIL}
              </pre>
            </div>

            <ol className="text-sm text-slate space-y-1.5 list-decimal list-inside">
              <li>Open Firebase Console → Project Settings → Your apps → Web App.</li>
              <li>Copy <code className="font-mono text-xs bg-well px-1 rounded">.env.example</code> to <code className="font-mono text-xs bg-well px-1 rounded">.env.local</code> and paste those values.</li>
              <li>Enable <strong>Google Sign-In</strong> in Firebase Authentication → Sign-in method.</li>
              <li>Restart <code className="font-mono text-xs bg-well px-1 rounded">npm run dev</code> and refresh this page.</li>
            </ol>
          </Card>
        )}

        {status === "signed_out" && (
          <Card className="w-full max-w-md space-y-6 p-8">
            <div className="space-y-2 text-center">
              <div className="w-14 h-14 rounded-2xl bg-brand-soft text-brand flex items-center justify-center mx-auto">
                <ShieldCheck className="w-7 h-7" />
              </div>
              <Badge tone="brand">Owner Access Only</Badge>
              <h1 className="text-2xl font-extrabold text-ink pt-1">Welcome Back</h1>
              <p className="text-sm text-muted">
                Sign in with the verified owner Google account (<strong>{SUPER_ADMIN_EMAIL}</strong>) to manage the single shared DevSam Academy database.
              </p>
            </div>

            {authErrorCode === "auth/unauthorized-domain" ? (
              <div className="rounded-input border border-warning/40 bg-warning-soft p-3.5 space-y-2.5 text-left">
                <div className="flex items-start gap-2 text-warning">
                  <AlertTriangle className="w-4 h-4 shrink-0 mt-0.5" />
                  <div className="text-xs font-extrabold">
                    Domain not authorized in Firebase Auth
                  </div>
                </div>
                <p className="text-xs text-slate leading-relaxed">
                  Add this exact hostname under <strong>Authentication → Settings → Authorized domains</strong> (no <code className="font-mono">https://</code> or trailing slash):
                </p>
                <div className="flex items-center justify-between gap-2 rounded-lg border border-border-strong bg-card px-2.5 py-2">
                  <code className="text-xs font-mono font-bold text-ink truncate">
                    {blockedHostname || "coaching-app-navy-omega.vercel.app"}
                  </code>
                  <button
                    type="button"
                    onClick={() => {
                      const domainToCopy = blockedHostname || "coaching-app-navy-omega.vercel.app";
                      navigator.clipboard?.writeText(domainToCopy);
                      toast(`Copied ${domainToCopy}`);
                    }}
                    className="inline-flex items-center gap-1 text-xs font-bold text-brand hover:underline shrink-0"
                  >
                    <Copy className="w-3.5 h-3.5" /> Copy
                  </button>
                </div>
                <a
                  href={FIREBASE_AUTH_SETTINGS_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 text-xs font-extrabold text-brand hover:underline"
                >
                  Open Firebase Authorized Domains <ExternalLink className="w-3.5 h-3.5" />
                </a>
              </div>
            ) : (
              authError && (
                <div className="rounded-input border border-danger/30 bg-danger-soft px-3.5 py-2.5 text-xs font-bold text-danger">
                  {authError}
                </div>
              )
            )}

            <Button
              variant="dark"
              size="lg"
              className="w-full"
              onClick={loginWithGoogle}
            >
              <svg className="w-4 h-4" viewBox="0 0 24 24">
                <path fill="currentColor" d="M21.35 11.1h-9.18v2.73h6.51c-.33 3.81-3.5 5.44-6.5 5.44C8.36 19.27 5 16.25 5 12c0-4.1 3.2-7.27 7.2-7.27 3.09 0 4.9 1.97 4.9 1.97L19 4.72S16.56 2 12.1 2C6.42 2 2.03 6.8 2.03 12c0 5.05 4.13 10 10.22 10 5.35 0 9.25-3.67 9.25-9.09 0-1.15-.15-1.81-.15-1.81Z" />
              </svg>
              Continue with Google
            </Button>

            <p className="text-[11px] text-center text-muted leading-relaxed">
              Protected by Firebase Auth + single-owner Firestore security rules. No other account or passcode can access or modify live data.
            </p>
          </Card>
        )}

        {status === "unauthorized" && (
          <Card className="w-full max-w-md space-y-5 p-8 text-center">
            <div className="w-14 h-14 rounded-2xl bg-danger-soft text-danger flex items-center justify-center mx-auto">
              <Lock className="w-7 h-7" />
            </div>
            <div className="space-y-1.5">
              <h1 className="text-xl font-extrabold text-ink">Owner Account Required</h1>
              <p className="text-sm text-muted">
                Signed in as <strong className="text-ink">{user?.email || "Unknown account"}</strong>. This Admin Panel is strictly locked to a single owner account.
              </p>
              {authError && (
                <p className="text-xs font-bold text-danger pt-1">{authError}</p>
              )}
            </div>
            <div className="rounded-input bg-well border border-border p-3 text-xs text-slate">
              Please sign out and log in with <strong>{SUPER_ADMIN_EMAIL}</strong>.
            </div>
            <Button variant="secondary" className="w-full" onClick={logout}>
              <LogOut className="w-4 h-4" /> Sign out & switch account
            </Button>
          </Card>
        )}
      </div>
    </div>
  );
};
