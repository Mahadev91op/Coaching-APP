"use client";

import React, { useEffect, useState } from "react";
import {
  LayoutDashboard,
  Layers,
  FileText,
  BookOpen,
  Megaphone,
  ShoppingBag,
  Tag,
  Compass,
  Users,
  Settings,
  ShieldCheck,
  Sun,
  Moon,
  LogOut,
  Menu,
  X,
} from "lucide-react";
import type { AdminModule } from "../lib/types";
import { useAdmin } from "../lib/auth";
import { Badge } from "./ui";

interface NavItem {
  id: AdminModule;
  label: string;
  group: string;
  icon: React.FC<{ className?: string }>;
}

const NAV_ITEMS: NavItem[] = [
  { id: "dashboard", label: "Dashboard", group: "Overview", icon: LayoutDashboard },
  { id: "batches", label: "Batches & Classroom", group: "Content", icon: Layers },
  { id: "notes", label: "Notes Store", group: "Content", icon: FileText },
  { id: "courses", label: "Courses Catalog", group: "Content", icon: BookOpen },
  { id: "announcements", label: "Announcements", group: "Content", icon: Megaphone },
  { id: "orders", label: "Orders & UPI", group: "Operations", icon: ShoppingBag },
  { id: "coupons", label: "Coupons & Referrals", group: "Operations", icon: Tag },
  { id: "students", label: "Students", group: "Operations", icon: Users },
  { id: "goals", label: "Goal Catalog", group: "System", icon: Compass },
  { id: "settings", label: "App Settings", group: "System", icon: Settings },
  { id: "admins", label: "Admin Allowlist", group: "System", icon: ShieldCheck },
];

export const Shell: React.FC<{
  activeModule: AdminModule;
  onSelect: (m: AdminModule) => void;
  pendingOrdersCount: number;
  liveClassesCount: number;
  children: React.ReactNode;
}> = ({ activeModule, onSelect, pendingOrdersCount, liveClassesCount, children }) => {
  const { user, role, isDark, toggleTheme, logout } = useAdmin();
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    if (!mobileOpen) return;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setMobileOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener("keydown", onKey);
    };
  }, [mobileOpen]);

  const activeLabel = NAV_ITEMS.find((i) => i.id === activeModule)?.label || "Dashboard";
  const groups = ["Overview", "Content", "Operations", "System"];

  const renderSidebarContent = () => (
    <div className="flex flex-col h-full">
      {/* Brand header */}
      <div className="flex items-center justify-between px-4 h-16 border-b border-border shrink-0">
        <div className="flex items-center gap-2.5">
          <img
            src="/images/devsam-logo.png"
            alt="DevSam Academy"
            className="w-9 h-9 rounded-input object-cover border border-border shrink-0"
          />
          <div className="min-w-0">
            <p className="text-sm font-extrabold text-ink leading-none truncate">DevSam Academy</p>
            <p className="text-[11px] font-semibold text-muted mt-0.5">Astryx Admin CMS</p>
          </div>
        </div>
        <button
          onClick={() => setMobileOpen(false)}
          className="lg:hidden w-8 h-8 rounded-lg flex items-center justify-center text-slate hover:bg-well"
          aria-label="Close navigation"
        >
          <X className="w-4 h-4" />
        </button>
      </div>

      {/* Nav sections */}
      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {groups.map((group) => (
          <div key={group}>
            <p className="px-2.5 mb-1.5 text-[10px] font-extrabold uppercase tracking-wider text-muted">
              {group}
            </p>
            <div className="space-y-0.5">
              {NAV_ITEMS.filter((item) => item.group === group).map((item) => {
                const Icon = item.icon;
                const active = activeModule === item.id;
                return (
                  <button
                    key={item.id}
                    onClick={() => {
                      onSelect(item.id);
                      setMobileOpen(false);
                    }}
                    className={`w-full flex items-center gap-2.5 px-3 h-10 rounded-input text-sm font-bold transition ${
                      active
                        ? "bg-brand-soft text-brand border border-brand/20"
                        : "text-slate hover:bg-well hover:text-ink border border-transparent"
                    }`}
                  >
                    <Icon className={`w-4 h-4 shrink-0 ${active ? "text-brand" : "text-muted"}`} />
                    <span className="truncate flex-1 text-left">{item.label}</span>
                    {item.id === "orders" && pendingOrdersCount > 0 && (
                      <span className="inline-flex items-center justify-center min-w-[20px] h-5 px-1.5 rounded-full bg-warning text-white text-[10px] font-extrabold tabular-nums">
                        {pendingOrdersCount}
                      </span>
                    )}
                    {item.id === "batches" && liveClassesCount > 0 && (
                      <span className="w-2 h-2 rounded-full bg-danger animate-pulse" title={`${liveClassesCount} live`} />
                    )}
                  </button>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      {/* Signed in footer */}
      <div className="p-3 border-t border-border bg-canvas/60 shrink-0 space-y-2.5">
        <div className="flex items-center gap-2.5 px-2 py-1">
          {user?.photoURL ? (
            <img
              src={user.photoURL}
              alt={user.displayName || "Admin"}
              className="w-9 h-9 rounded-full border border-border-strong object-cover shrink-0"
              referrerPolicy="no-referrer"
            />
          ) : (
            <div className="w-9 h-9 rounded-full bg-brand-soft text-brand font-extrabold text-xs flex items-center justify-center shrink-0">
              {(user?.displayName || user?.email || "A").slice(0, 2).toUpperCase()}
            </div>
          )}
          <div className="min-w-0 flex-1">
            <p className="text-xs font-extrabold text-ink truncate">
              {user?.displayName || "Admin"}
            </p>
            <p className="text-[11px] text-muted truncate">{user?.email}</p>
          </div>
        </div>
        <div className="flex items-center justify-between px-2">
          <Badge tone={role === "SUPER_ADMIN" ? "brand" : "success"}>
            {role === "SUPER_ADMIN" ? "Super Admin" : "Editor"}
          </Badge>
          <button
            onClick={logout}
            className="inline-flex items-center gap-1 text-xs font-bold text-muted hover:text-danger"
          >
            <LogOut className="w-3.5 h-3.5" /> Sign out
          </button>
        </div>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-canvas flex overflow-x-hidden">
      {/* Desktop sidebar */}
      <aside className="hidden lg:block w-64 shrink-0 border-r border-border bg-card sticky top-0 h-screen">
        {renderSidebarContent()}
      </aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div className="fixed inset-0 bg-ink/40 backdrop-blur-[2px]" onClick={() => setMobileOpen(false)} />
          <aside className="relative z-10 w-72 max-w-[85vw] bg-card h-full border-r border-border-strong">
            {renderSidebarContent()}
          </aside>
        </div>
      )}

      {/* Main content area */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 h-14 sm:h-16 bg-card/95 backdrop-blur-md border-b border-border px-3 sm:px-6 lg:px-8 flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5 min-w-0">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="lg:hidden w-9 h-9 sm:w-10 sm:h-10 rounded-input border border-border-strong flex items-center justify-center text-ink hover:bg-well shrink-0"
              aria-label="Open menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="flex items-center gap-2 min-w-0">
              <span className="w-2 h-2 rounded-full bg-success shrink-0" />
              <span className="lg:hidden text-sm font-extrabold text-ink truncate">
                {activeLabel}
              </span>
              <span className="hidden lg:inline text-xs font-bold text-muted truncate">
                Live Firestore Connected
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            {pendingOrdersCount > 0 && (
              <button
                onClick={() => onSelect("orders")}
                className="hidden sm:inline-flex items-center gap-1.5 h-9 px-3 rounded-full bg-warning-soft text-warning border border-warning/25 text-xs font-extrabold"
              >
                {pendingOrdersCount} pending UPI order{pendingOrdersCount > 1 ? "s" : ""}
              </button>
            )}
            <button
              onClick={toggleTheme}
              aria-label="Toggle color theme"
              className="w-10 h-10 rounded-input border border-border-strong bg-card hover:bg-well flex items-center justify-center text-ink"
            >
              {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-[1440px] w-full mx-auto">
          {children}
        </main>
      </div>
    </div>
  );
};
