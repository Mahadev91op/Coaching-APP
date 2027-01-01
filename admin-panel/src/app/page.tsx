"use client";

import dynamic from "next/dynamic";

const AdminApp = dynamic(() => import("../modules/AdminApp"), {
  ssr: false,
  loading: () => (
    <div className="min-h-screen bg-canvas flex items-center justify-center p-6">
      <div className="rounded-panel border border-border-strong bg-card px-8 py-10 text-center max-w-sm w-full">
        <div className="w-9 h-9 rounded-full border-2 border-brand border-t-transparent animate-spin mx-auto" />
        <p className="text-sm font-extrabold text-ink mt-4">Loading Admin CMS…</p>
        <p className="text-xs text-muted mt-1">Connecting to DevSam Academy</p>
      </div>
    </div>
  ),
});

export default function Page() {
  return <AdminApp />;
}
