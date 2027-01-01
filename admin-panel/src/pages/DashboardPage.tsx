import React from "react";
import {
  Layers,
  ShoppingBag,
  Users,
  Megaphone,
  FileText,
  Radio,
  Plus,
  ArrowRight,
  CheckCircle2,
  Clock,
} from "lucide-react";
import type { AdminModule, AnnouncementItem, BatchItem, OrderRecord, StandaloneNote, UserProfile } from "../lib/types";
import { formatInr, formatTimestamp } from "../lib/utils";
import { Badge, Button, Card, EmptyState, SectionHeader, StatCard } from "../components/ui";

export const DashboardPage: React.FC<{
  batches: BatchItem[];
  notes: StandaloneNote[];
  announcements: AnnouncementItem[];
  orders: OrderRecord[];
  students: UserProfile[];
  liveClassesCount: number;
  onNavigate: (m: AdminModule) => void;
}> = ({
  batches,
  notes,
  announcements,
  orders,
  students,
  liveClassesCount,
  onNavigate,
}) => {
  const pendingOrders = orders.filter(
    (o) => o.status === "PENDING_VERIFICATION" || o.status === "PAYMENT_PENDING"
  );
  const approvedRevenue = orders
    .filter((o) => o.status === "APPROVED")
    .reduce((acc, o) => acc + (Number(o.finalAmountInr) || 0), 0);
  const activeBatches = batches.filter((b) => b.isEnabled).length;
  const activeNotices = announcements.filter(
    (a) => a.isActive && (!a.expiresAtMillis || a.expiresAtMillis > Date.now())
  ).length;

  return (
    <div className="space-y-6 animate-fade-up">
      <SectionHeader
        title="Command Dashboard"
        subtitle="Real-time overview of DevSam Academy content, orders, live classes, and students."
        action={
          <>
            <Button variant="secondary" onClick={() => onNavigate("announcements")}>
              <Plus className="w-4 h-4" /> New Notice
            </Button>
            <Button variant="primary" onClick={() => onNavigate("batches")}>
              <Plus className="w-4 h-4" /> Manage Batches
            </Button>
          </>
        }
      />

      {/* Primary KPI Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-4">
        <StatCard
          label="Pending UPI Orders"
          value={pendingOrders.length}
          helper={pendingOrders.length > 0 ? "Needs manual verification" : "All orders verified"}
          icon={<ShoppingBag className="w-5 h-5" />}
          tone={pendingOrders.length > 0 ? "warning" : "success"}
          onClick={() => onNavigate("orders")}
        />
        <StatCard
          label="Verified Revenue"
          value={formatInr(approvedRevenue)}
          helper={`${orders.filter((o) => o.status === "APPROVED").length} approved orders`}
          icon={<CheckCircle2 className="w-5 h-5" />}
          tone="success"
          onClick={() => onNavigate("orders")}
        />
        <StatCard
          label="Live Batches"
          value={`${activeBatches} / ${batches.length}`}
          helper="Visible on student app"
          icon={<Layers className="w-5 h-5" />}
          tone="brand"
          onClick={() => onNavigate("batches")}
        />
        <StatCard
          label="Registered Students"
          value={students.length}
          helper="Owner-protected profiles"
          icon={<Users className="w-5 h-5" />}
          tone="brand"
          onClick={() => onNavigate("students")}
        />
        <StatCard
          label="Active Notices"
          value={activeNotices}
          helper={`${announcements.length} total announcements`}
          icon={<Megaphone className="w-5 h-5" />}
          tone="neutral"
          onClick={() => onNavigate("announcements")}
        />
        <StatCard
          label="Live & Notes"
          value={`${liveClassesCount} Live · ${notes.length} Notes`}
          helper="Across enrolled batches"
          icon={<Radio className="w-5 h-5" />}
          tone={liveClassesCount > 0 ? "danger" : "neutral"}
          onClick={() => onNavigate("notes")}
        />
      </div>

      {/* Quick Actions + Pending Orders Queue */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
        <Card className="lg:col-span-2">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h2 className="text-base font-extrabold text-ink">Pending Order Verification</h2>
              <p className="text-xs text-muted">Latest UPI orders waiting for approval & enrollment unlock.</p>
            </div>
            <Button variant="ghost" size="sm" onClick={() => onNavigate("orders")}>
              View all <ArrowRight className="w-3.5 h-3.5" />
            </Button>
          </div>

          {pendingOrders.length === 0 ? (
            <EmptyState
              icon={<Clock className="w-6 h-6" />}
              title="Zero pending orders"
              description="New manual UPI orders submitted from the Android app will show up here in real time."
            />
          ) : (
            <div className="divide-y divide-border">
              {pendingOrders.slice(0, 6).map((ord) => (
                <div
                  key={ord.id}
                  onClick={() => onNavigate("orders")}
                  className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2 cursor-pointer hover:bg-well/60 -mx-2 px-2 rounded-lg transition"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-2">
                      <p className="text-sm font-extrabold text-ink truncate">{ord.userName || ord.userEmail}</p>
                      <Badge tone="warning">Pending</Badge>
                    </div>
                    <p className="text-xs text-muted truncate mt-0.5">
                      {ord.itemTitle} • UTR: <span className="font-mono font-bold text-slate">{ord.utrNumber}</span>
                    </p>
                  </div>
                  <div className="flex items-center gap-3 shrink-0">
                    <div className="text-right">
                      <p className="text-sm font-extrabold text-ink tabular-nums">
                        {formatInr(ord.finalAmountInr)}
                      </p>
                      <p className="text-[11px] text-muted">{formatTimestamp(ord.createdAt)}</p>
                    </div>
                    <ArrowRight className="w-4 h-4 text-muted" />
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>

        <Card>
          <h2 className="text-base font-extrabold text-ink mb-1">Quick Shortcuts</h2>
          <p className="text-xs text-muted mb-4">Jump directly into high-frequency edits.</p>
          <div className="space-y-2.5">
            {[
              { label: "Batches, Syllabus & Live", desc: "Add lectures, PDFs, live classes", icon: Layers, to: "batches" as AdminModule },
              { label: "Notes Store", desc: "Upload PDFs or image note packs", icon: FileText, to: "notes" as AdminModule },
              { label: "Announcements & Expiry", desc: "Pin urgent notices with IST timer", icon: Megaphone, to: "announcements" as AdminModule },
              { label: "UPI & Payment Settings", desc: "Change UPI ID, WhatsApp & timer", icon: ShoppingBag, to: "settings" as AdminModule },
            ].map((q) => {
              const Icon = q.icon;
              return (
                <button
                  key={q.label}
                  onClick={() => onNavigate(q.to)}
                  className="w-full flex items-center gap-3 p-3 rounded-input border border-border bg-canvas hover:border-brand/50 hover:bg-brand-soft/40 text-left transition"
                >
                  <div className="w-9 h-9 rounded-lg bg-card border border-border flex items-center justify-center text-brand shrink-0">
                    <Icon className="w-4 h-4" />
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-bold text-ink truncate">{q.label}</p>
                    <p className="text-[11px] text-muted truncate">{q.desc}</p>
                  </div>
                  <ArrowRight className="w-4 h-4 text-muted shrink-0" />
                </button>
              );
            })}
          </div>
        </Card>
      </div>
    </div>
  );
};
