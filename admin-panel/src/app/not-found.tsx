import Link from "next/link";

export default function NotFound() {
  return (
    <div className="min-h-screen bg-canvas flex items-center justify-center p-6 text-center">
      <div className="max-w-md rounded-panel border border-border-strong bg-card p-8 space-y-3">
        <h1 className="text-2xl font-extrabold text-ink">Page not found</h1>
        <p className="text-sm text-muted">Return to the DevSam Academy Admin Dashboard.</p>
        <Link
          href="/"
          className="inline-flex items-center justify-center h-10 px-4 rounded-input bg-brand text-white text-sm font-bold"
        >
          Go to Dashboard
        </Link>
      </div>
    </div>
  );
}
