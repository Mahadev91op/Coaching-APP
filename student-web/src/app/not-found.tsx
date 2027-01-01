import Link from "next/link";
import { Home, Search } from "lucide-react";

export default function NotFound() {
  return (
    <div className="max-w-lg mx-auto py-20 text-center space-y-4 animate-fade-up">
      <div className="w-14 h-14 rounded-2xl bg-well text-muted flex items-center justify-center mx-auto">
        <Search className="w-6 h-6" />
      </div>
      <h1 className="text-3xl font-extrabold text-ink">Page not found</h1>
      <p className="text-sm text-muted">
        This page may have been moved or doesn&apos;t exist. Head back to DevSam Academy Home to continue learning.
      </p>
      <div className="pt-2">
        <Link
          href="/"
          className="inline-flex items-center gap-2 h-11 px-5 rounded-input bg-brand text-white text-sm font-bold hover:opacity-90"
        >
          <Home className="w-4 h-4" /> Back to Home
        </Link>
      </div>
    </div>
  );
}
