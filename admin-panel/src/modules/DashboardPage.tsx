"use client";

import React, { useMemo } from "react";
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
  TrendingUp,
  PieChart as PieChartIcon,
  Award,
} from "lucide-react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import type {
  AdminModule,
  AnnouncementItem,
  BatchItem,
  OrderRecord,
  StandaloneNote,
  UserProfile,
} from "../lib/types";
import { formatInr, formatTimestamp } from "../lib/utils";
import { Badge, Button, Card, EmptyState, SectionHeader, StatCard } from "../components/ui";

const STATUS_COLORS = {
  APPROVED: "rgb(var(--astryx-success))",
  PENDING: "rgb(var(--astryx-warning))",
  REJECTED: "rgb(var(--astryx-danger))",
};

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
  const approvedOrders = orders.filter((o) => o.status === "APPROVED");
  const rejectedOrders = orders.filter((o) => o.status === "REJECTED");

  const approvedRevenue = approvedOrders.reduce(
    (acc, o) => acc + (Number(o.finalAmountInr) || 0),
    0
  );
  const activeBatches = batches.filter((b) => b.isEnabled !== false).length;
  const activeNotices = announcements.filter(
    (a) => a.isActive !== false && (!a.expiresAtMillis || a.expiresAtMillis > Date.now())
  ).length;

  // 14-day verified revenue trend
  const revenueSeries = useMemo(() => {
    const days: { key: string; label: string; revenue: number; orders: number }[] = [];
    const now = new Date();
    const bucketMap = new Map<string, { revenue: number; orders: number }>();

    for (let i = 13; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() - i);
      const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(
        d.getDate()
      ).padStart(2, "0")}`;
      const label = d.toLocaleDateString("en-IN", { day: "2-digit", month: "short" });
      bucketMap.set(key, { revenue: 0, orders: 0 });
      days.push({ key, label, revenue: 0, orders: 0 });
    }

    for (const ord of approvedOrders) {
      if (!ord.createdAt?.seconds) continue;
      const d = new Date(ord.createdAt.seconds * 1000);
      const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(
        d.getDate()
      ).padStart(2, "0")}`;
      const slot = bucketMap.get(key);
      if (slot) {
        slot.revenue += Number(ord.finalAmountInr) || 0;
        slot.orders += 1;
      }
    }

    return days.map((row) => {
      const hit = bucketMap.get(row.key)!;
      return { label: row.label, revenue: hit.revenue, orders: hit.orders };
    });
  }, [approvedOrders]);

  // Order status breakdown donut
  const statusData = useMemo(
    () =>
      [
        { name: "Approved", value: approvedOrders.length, color: STATUS_COLORS.APPROVED },
        { name: "Pending", value: pendingOrders.length, color: STATUS_COLORS.PENDING },
        { name: "Rejected", value: rejectedOrders.length, color: STATUS_COLORS.REJECTED },
      ].filter((d) => d.value > 0),
    [approvedOrders.length, pendingOrders.length, rejectedOrders.length]
  );

  // Top 5 batches / items by approved revenue
  const topItemsData = useMemo(() => {
    const totals = new Map<string, { name: string; revenue: number; count: number }>();
    for (const ord of approvedOrders) {
      const label = (ord.itemTitle || ord.itemId || "Item").slice(0, 26);
      const cur = totals.get(ord.itemId || label) || { name: label, revenue: 0, count: 0 };
      cur.revenue += Number(ord.finalAmountInr) || 0;
      cur.count += 1;
      totals.set(ord.itemId || label, cur);
    }
    return Array.from(totals.values())
      .sort((a, b) => b.revenue - a.revenue)
      .slice(0, 5);
  }, [approvedOrders]);

  const has14DayRevenue = revenueSeries.some((d) => d.revenue > 0);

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
          helper={`${approvedOrders.length} approved orders`}
          icon={<CheckCircle2 className="w-5 h-5" />}
          tone="success"
          onClick={() => onNavigate("orders")}
        />
        <StatCard
          label="Live Batches"
          value={`${activeBatches} / ${batches.length}`}
          helper="Visible on student app & web"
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

      {/* Analytics Charts Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
        <Card className="lg:col-span-8">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2.5">
              <div className="w-9 h-9 rounded-input bg-brand-soft text-brand flex items-center justify-center">
                <TrendingUp className="w-4 h-4" />
              </div>
              <div>
                <h2 className="text-base font-extrabold text-ink">14-Day Verified Revenue</h2>
                <p className="text-xs text-muted">Daily approved order totals (INR).</p>
              </div>
            </div>
            <Badge tone="success">{formatInr(revenueSeries.reduce((s, r) => s + r.revenue, 0))}</Badge>
          </div>
          {!has14DayRevenue ? (
            <div className="h-[240px] flex flex-col items-center justify-center text-center rounded-input border border-dashed border-border bg-canvas/50 px-4">
              <TrendingUp className="w-6 h-6 text-muted mb-2" />
              <p className="text-sm font-bold text-ink">No verified revenue in the last 14 days</p>
              <p className="text-xs text-muted mt-0.5">
                Approved UPI and Razorpay orders will plot daily here automatically.
              </p>
            </div>
          ) : (
            <div className="h-[240px] w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={revenueSeries} margin={{ top: 8, right: 8, left: -12, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="rgb(var(--astryx-border))" vertical={false} />
                  <XAxis
                    dataKey="label"
                    tick={{ fontSize: 11, fill: "rgb(var(--astryx-muted))" }}
                    axisLine={false}
                    tickLine={false}
                  />
                  <YAxis
                    tick={{ fontSize: 11, fill: "rgb(var(--astryx-muted))" }}
                    axisLine={false}
                    tickLine={false}
                    tickFormatter={(v) => `₹${v}`}
                  />
                  <Tooltip
                    formatter={(val: number) => [formatInr(val), "Revenue"]}
                    contentStyle={{
                      backgroundColor: "rgb(var(--astryx-card))",
                      borderColor: "rgb(var(--astryx-border-strong))",
                      borderRadius: "10px",
                      fontSize: "12px",
                      fontWeight: 700,
                      color: "rgb(var(--astryx-ink))",
                    }}
                  />
                  <Bar
                    dataKey="revenue"
                    fill="rgb(var(--astryx-brand))"
                    radius={[6, 6, 0, 0]}
                    maxBarSize={32}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>

        <Card className="lg:col-span-4 flex flex-col">
          <div className="flex items-center gap-2.5 mb-3">
            <div className="w-9 h-9 rounded-input bg-success-soft text-success flex items-center justify-center">
              <PieChartIcon className="w-4 h-4" />
            </div>
            <div>
              <h2 className="text-base font-extrabold text-ink">Order Status Mix</h2>
              <p className="text-xs text-muted">{orders.length} total orders</p>
            </div>
          </div>
          {statusData.length === 0 ? (
            <div className="flex-1 min-h-[200px] flex flex-col items-center justify-center text-center rounded-input border border-dashed border-border bg-canvas/50 px-4">
              <PieChartIcon className="w-6 h-6 text-muted mb-2" />
              <p className="text-sm font-bold text-ink">No orders recorded yet</p>
              <p className="text-xs text-muted mt-0.5">Order status ratios will appear once checkouts start.</p>
            </div>
          ) : (
            <div className="flex-1 flex flex-col justify-between">
              <div className="h-[180px] w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={statusData}
                      dataKey="value"
                      nameKey="name"
                      cx="50%"
                      cy="50%"
                      innerRadius={48}
                      outerRadius={74}
                      paddingAngle={3}
                    >
                      {statusData.map((entry) => (
                        <Cell key={entry.name} fill={entry.color} stroke="none" />
                      ))}
                    </Pie>
                    <Tooltip
                      contentStyle={{
                        backgroundColor: "rgb(var(--astryx-card))",
                        borderColor: "rgb(var(--astryx-border-strong))",
                        borderRadius: "10px",
                        fontSize: "12px",
                        fontWeight: 700,
                      }}
                    />
                  </PieChart>
                </ResponsiveContainer>
              </div>
              <div className="grid grid-cols-3 gap-2 pt-2 border-t border-border">
                {[
                  { label: "Approved", value: approvedOrders.length, dot: "bg-success" },
                  { label: "Pending", value: pendingOrders.length, dot: "bg-warning" },
                  { label: "Rejected", value: rejectedOrders.length, dot: "bg-danger" },
                ].map((item) => (
                  <div key={item.label} className="text-center">
                    <div className="inline-flex items-center gap-1 text-[11px] font-bold text-muted">
                      <span className={`w-2 h-2 rounded-full ${item.dot}`} />
                      {item.label}
                    </div>
                    <p className="text-sm font-extrabold text-ink tabular-nums">{item.value}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </Card>
      </div>

      {/* Top Selling Items BarChart */}
      {topItemsData.length > 0 && (
        <Card>
          <div className="flex items-center gap-2.5 mb-4">
            <div className="w-9 h-9 rounded-input bg-warning-soft text-warning flex items-center justify-center">
              <Award className="w-4 h-4" />
            </div>
            <div>
              <h2 className="text-base font-extrabold text-ink">Top Batches & Notes by Revenue</h2>
              <p className="text-xs text-muted">Top 5 items ranked by verified order totals.</p>
            </div>
          </div>
          <div className="h-[220px] w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart
                data={topItemsData}
                layout="vertical"
                margin={{ top: 0, right: 16, left: 12, bottom: 0 }}
              >
                <CartesianGrid strokeDasharray="3 3" stroke="rgb(var(--astryx-border))" horizontal={false} />
                <XAxis
                  type="number"
                  tick={{ fontSize: 11, fill: "rgb(var(--astryx-muted))" }}
                  axisLine={false}
                  tickLine={false}
                  tickFormatter={(v) => `₹${v}`}
                />
                <YAxis
                  type="category"
                  dataKey="name"
                  width={120}
                  tick={{ fontSize: 10, fill: "rgb(var(--astryx-ink))", fontWeight: 600 }}
                  axisLine={false}
                  tickLine={false}
                />
                <Tooltip
                  formatter={(val: number) => [formatInr(val), "Revenue"]}
                  contentStyle={{
                    backgroundColor: "rgb(var(--astryx-card))",
                    borderColor: "rgb(var(--astryx-border-strong))",
                    borderRadius: "10px",
                    fontSize: "12px",
                    fontWeight: 700,
                  }}
                />
                <Bar
                  dataKey="revenue"
                  fill="rgb(var(--astryx-success))"
                  radius={[0, 6, 6, 0]}
                  maxBarSize={26}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>
      )}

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
              description="New manual UPI orders submitted from the Android app or website will show up here in real time."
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
              { label: "UPI & Payment Settings", desc: "Change UPI ID, health check & timer", icon: ShoppingBag, to: "settings" as AdminModule },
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
