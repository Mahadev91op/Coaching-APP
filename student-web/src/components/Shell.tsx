"use client";

import React, { useEffect, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  Home,
  Layers,
  PlaySquare,
  FileText,
  User,
  BookOpen,
  Megaphone,
  Menu,
  X,
  Sun,
  Moon,
  GraduationCap,
  ChevronDown,
  Flame,
  LogOut,
  LogIn,
} from "lucide-react";
import { useApp } from "@/lib/store";
import { AuthModal, GoalPickerModal } from "./Modals";
import { Badge, Button, ToastViewport } from "./ui";

const PRIMARY_NAV = [
  { href: "/", label: "Home", icon: Home },
  { href: "/batches", label: "Batches", icon: Layers },
  { href: "/classroom", label: "My Classes", icon: PlaySquare },
  { href: "/notes", label: "Notes", icon: FileText },
  { href: "/profile", label: "Profile", icon: User },
];

const SECONDARY_NAV = [
  { href: "/courses", label: "Courses Catalog", icon: BookOpen },
  { href: "/announcements", label: "Announcements", icon: Megaphone },
];

export const Shell: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const pathname = usePathname();
  const {
    user,
    profile,
    selectedCategory,
    selectedGoalLabel,
    setGoalModalOpen,
    openAuthModal,
    logout,
    isDark,
    toggleTheme,
    toasts,
    dismissToast,
  } = useApp();

  const [drawerOpen, setDrawerOpen] = useState(false);
  const [hideBottomNav, setHideBottomNav] = useState(false);

  // Auto-hide bottom bar on scroll down (mirroring Android SlimBottomNavigationBar)
  useEffect(() => {
    let lastY = window.scrollY;
    const onScroll = () => {
      const y = window.scrollY;
      if (y > 120 && y > lastY + 8) setHideBottomNav(true);
      else if (y < lastY - 8 || y < 60) setHideBottomNav(false);
      lastY = y;
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  const isActive = (href: string) => {
    if (href === "/") return pathname === "/";
    return pathname.startsWith(href);
  };

  // Hide chrome during focused MCQ exam route for distraction-free mode
  const isExamMode = /\/classroom\/[^/]+\/tests\/[^/]+/.test(pathname);

  if (isExamMode) {
    return (
      <>
        <main className="min-h-screen bg-canvas">{children}</main>
        <AuthModal />
        <ToastViewport toasts={toasts} onDismiss={dismissToast} />
      </>
    );
  }

  const goalLabel = selectedGoalLabel || (selectedCategory === "All" ? "All Exams" : selectedCategory);

  return (
    <div className="min-h-screen bg-canvas flex flex-col">
      {/* Top Navbar */}
      <header className="sticky top-0 z-40 h-16 bg-card/90 backdrop-blur-md border-b border-border">
        <div className="max-w-7xl mx-auto h-full px-4 sm:px-6 flex items-center justify-between gap-3">
          {/* Left: Hamburger + Brand */}
          <div className="flex items-center gap-2.5 min-w-0">
            <button
              onClick={() => setDrawerOpen(true)}
              aria-label="Open menu"
              className="lg:hidden w-10 h-10 rounded-input border border-border-strong bg-card hover:bg-well flex items-center justify-center text-ink shrink-0"
            >
              <Menu className="w-5 h-5" />
            </button>
            <Link href="/" className="flex items-center gap-2.5 min-w-0">
              <div className="w-9 h-9 rounded-input bg-ink text-card flex items-center justify-center shrink-0">
                <GraduationCap className="w-5 h-5" />
              </div>
              <div className="min-w-0">
                <p className="text-sm sm:text-base font-extrabold text-ink leading-none truncate">
                  DevSam Academy
                </p>
                <p className="hidden sm:block text-[11px] font-semibold text-muted mt-0.5">
                  Learn Smart • Score High
                </p>
              </div>
            </Link>
          </div>

          {/* Center: Desktop Navigation */}
          <nav className="hidden lg:flex items-center gap-1">
            {[...PRIMARY_NAV.slice(0, 4), ...SECONDARY_NAV].map((item) => {
              const active = isActive(item.href);
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  className={`px-3 h-9 rounded-lg inline-flex items-center text-sm font-bold transition whitespace-nowrap ${
                    active
                      ? "bg-brand-soft text-brand"
                      : "text-slate hover:bg-well hover:text-ink"
                  }`}
                >
                  {item.label === "Courses Catalog" ? "Courses" : item.label}
                </Link>
              );
            })}
          </nav>

          {/* Right: Goal Pill + Streak + Theme + Auth */}
          <div className="flex items-center gap-2 shrink-0">
            <button
              onClick={() => setGoalModalOpen(true)}
              className="hidden sm:inline-flex items-center gap-1.5 h-9 px-3 rounded-full bg-well border border-border-strong text-xs font-extrabold text-ink hover:border-brand/50 transition max-w-[160px]"
            >
              <span className="truncate">{goalLabel}</span>
              <ChevronDown className="w-3.5 h-3.5 text-muted shrink-0" />
            </button>

            {user && (profile?.streakDays || 0) > 0 && (
              <Link
                href="/profile"
                title="Daily Study Streak"
                className="hidden md:inline-flex items-center gap-1 h-9 px-2.5 rounded-full bg-warning-soft text-warning border border-warning/25 text-xs font-extrabold tabular-nums"
              >
                <Flame className="w-3.5 h-3.5" /> {profile?.streakDays}
              </Link>
            )}

            <button
              onClick={toggleTheme}
              aria-label="Toggle color theme"
              className="w-10 h-10 rounded-input border border-border-strong bg-card hover:bg-well flex items-center justify-center text-ink"
            >
              {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>

            {user ? (
              <Link
                href="/profile"
                className="flex items-center gap-2 h-10 pl-1.5 pr-3 rounded-full border border-border-strong bg-card hover:bg-well transition"
              >
                {user.photoURL ? (
                  <img
                    src={user.photoURL}
                    alt={user.displayName || "Student"}
                    className="w-7 h-7 rounded-full object-cover"
                    referrerPolicy="no-referrer"
                  />
                ) : (
                  <div className="w-7 h-7 rounded-full bg-brand-soft text-brand text-xs font-extrabold flex items-center justify-center">
                    {(user.displayName || "S").slice(0, 1).toUpperCase()}
                  </div>
                )}
                <span className="hidden sm:inline text-xs font-extrabold text-ink max-w-[100px] truncate">
                  {user.displayName?.split(" ")[0] || "Profile"}
                </span>
              </Link>
            ) : (
              <Button
                variant="dark"
                size="sm"
                onClick={() =>
                  openAuthModal("Sign in with Google to sync courses, test scores & notes.")
                }
                className="h-10 px-3.5"
              >
                <LogIn className="w-4 h-4" />
                <span>Sign In</span>
              </Button>
            )}
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 pt-5 pb-28 lg:pb-12">
        {children}
      </main>

      {/* Desktop Footer */}
      <footer className="hidden lg:block border-t border-border bg-card/60">
        <div className="max-w-7xl mx-auto px-6 py-6 flex items-center justify-between text-xs text-muted">
          <div className="flex items-center gap-2 font-bold text-slate">
            <GraduationCap className="w-4 h-4 text-brand" />
            DevSam Academy — Synced with Android App
          </div>
          <div className="flex items-center gap-5 font-semibold">
            <Link href="/batches" className="hover:text-ink">Batches</Link>
            <Link href="/notes" className="hover:text-ink">Notes Store</Link>
            <Link href="/courses" className="hover:text-ink">Courses</Link>
            <Link href="/announcements" className="hover:text-ink">Announcements</Link>
          </div>
        </div>
      </footer>

      {/* Mobile Slim Auto-Hiding Bottom Nav (58px) */}
      <nav
        className={`lg:hidden fixed bottom-0 inset-x-0 z-30 h-[62px] bg-card/95 backdrop-blur-md border-t border-border flex items-center justify-around px-1 transition-transform duration-200 ${
          hideBottomNav ? "translate-y-full" : "translate-y-0"
        }`}
      >
        {PRIMARY_NAV.map((item) => {
          const Icon = item.icon;
          const active = isActive(item.href);
          return (
            <Link
              key={item.href}
              href={item.href}
              className={`flex flex-col items-center justify-center gap-0.5 min-w-[60px] h-12 rounded-xl transition ${
                active ? "text-brand" : "text-muted"
              }`}
            >
              <Icon className="w-5 h-5" strokeWidth={active ? 2.4 : 1.9} />
              <span className={`text-[10px] ${active ? "font-extrabold" : "font-semibold"}`}>
                {item.label}
              </span>
            </Link>
          );
        })}
      </nav>

      {/* Mobile Slide-Over Drawer */}
      {drawerOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div
            className="fixed inset-0 bg-ink/40 backdrop-blur-[2px]"
            onClick={() => setDrawerOpen(false)}
          />
          <aside className="relative z-10 w-72 max-w-[85vw] bg-card h-full border-r border-border-strong flex flex-col p-4">
            <div className="flex items-center justify-between pb-4 border-b border-border">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-input bg-ink text-card flex items-center justify-center">
                  <GraduationCap className="w-5 h-5" />
                </div>
                <div>
                  <p className="text-sm font-extrabold text-ink">DevSam Academy</p>
                  <Badge tone="brand" className="mt-0.5">{goalLabel}</Badge>
                </div>
              </div>
              <button
                onClick={() => setDrawerOpen(false)}
                aria-label="Close drawer"
                className="w-9 h-9 rounded-lg hover:bg-well flex items-center justify-center text-slate"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="py-4 space-y-1 flex-1 overflow-y-auto">
              <button
                onClick={() => {
                  setDrawerOpen(false);
                  setGoalModalOpen(true);
                }}
                className="w-full mb-3 flex items-center justify-between px-3 h-10 rounded-input bg-well border border-border-strong text-xs font-extrabold text-ink"
              >
                <span>Change Exam Goal</span>
                <ChevronDown className="w-4 h-4 text-muted" />
              </button>
              {[...PRIMARY_NAV, ...SECONDARY_NAV].map((item) => {
                const Icon = item.icon;
                const active = isActive(item.href);
                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    onClick={() => setDrawerOpen(false)}
                    className={`flex items-center gap-3 px-3 h-11 rounded-input text-sm font-bold ${
                      active ? "bg-brand-soft text-brand" : "text-slate hover:bg-well hover:text-ink"
                    }`}
                  >
                    <Icon className="w-4 h-4" />
                    {item.label}
                  </Link>
                );
              })}
            </div>

            <div className="pt-3 border-t border-border">
              {user ? (
                <Button
                  variant="secondary"
                  className="w-full"
                  onClick={() => {
                    setDrawerOpen(false);
                    void logout();
                  }}
                >
                  <LogOut className="w-4 h-4" /> Sign out
                </Button>
              ) : (
                <Button
                  variant="dark"
                  className="w-full"
                  onClick={() => {
                    setDrawerOpen(false);
                    openAuthModal();
                  }}
                >
                  <LogIn className="w-4 h-4" /> Sign in with Google
                </Button>
              )}
            </div>
          </aside>
        </div>
      )}

      <AuthModal />
      <GoalPickerModal />
      <ToastViewport toasts={toasts} onDismiss={dismissToast} />
    </div>
  );
};
