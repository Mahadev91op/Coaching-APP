"use client";

import React, { useMemo, useState } from "react";
import {
  Search,
  ShoppingBag,
  CheckCircle2,
  XCircle,
  Eye,
  Copy,
  RefreshCw,
  Download,
} from "lucide-react";
import { doc, serverTimestamp, writeBatch } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { OrderRecord } from "../lib/types";
import { exportRowsToCsv, formatInr, formatTimestamp } from "../lib/utils";
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  Drawer,
  EmptyState,
  Input,
  SectionHeader,
} from "../components/ui";

interface OrdersPageProps {
  orders: OrderRecord[];
  loading: boolean;
  onRefresh: () => Promise<void>;
}

type OrderTab = "PENDING" | "APPROVED" | "REJECTED" | "ALL";

export const OrdersPage: React.FC<OrdersPageProps> = ({ orders, loading, onRefresh }) => {
  const { toast, user } = useAdmin();
  const [tab, setTab] = useState<OrderTab>("PENDING");
  const [methodFilter, setMethodFilter] = useState<"ALL" | "UPI_MANUAL" | "RAZORPAY">("ALL");
  const [search, setSearch] = useState("");
  const [selected, setSelected] = useState<OrderRecord | null>(null);
  const [confirmApprove, setConfirmApprove] = useState<OrderRecord | null>(null);
  const [confirmReject, setConfirmReject] = useState<OrderRecord | null>(null);
  const [busy, setBusy] = useState(false);

  const counts = useMemo(() => {
    const pending = orders.filter(
      (o) => o.status === "PENDING_VERIFICATION" || o.status === "PAYMENT_PENDING"
    ).length;
    const approved = orders.filter((o) => o.status === "APPROVED").length;
    const rejected = orders.filter((o) => o.status === "REJECTED").length;
    return { pending, approved, rejected };
  }, [orders]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return orders.filter((o) => {
      const isPending =
        o.status === "PENDING_VERIFICATION" || o.status === "PAYMENT_PENDING";
      if (tab === "PENDING" && !isPending) return false;
      if (tab === "APPROVED" && o.status !== "APPROVED") return false;
      if (tab === "REJECTED" && o.status !== "REJECTED") return false;
      if (methodFilter !== "ALL" && o.paymentMethod !== methodFilter) return false;
      if (!q) return true;
      return (
        (o.userName || "").toLowerCase().includes(q) ||
        (o.userEmail || "").toLowerCase().includes(q) ||
        (o.utrNumber || "").toLowerCase().includes(q) ||
        (o.orderCode || "").toLowerCase().includes(q) ||
        (o.itemTitle || "").toLowerCase().includes(q)
      );
    });
  }, [orders, tab, methodFilter, search]);

  const statusBadge = (status: OrderRecord["status"]) => {
    if (status === "APPROVED") return <Badge tone="success">Approved</Badge>;
    if (status === "REJECTED") return <Badge tone="danger">Rejected</Badge>;
    if (status === "PENDING_VERIFICATION") return <Badge tone="warning">Verify UTR</Badge>;
    return <Badge tone="neutral">Pending</Badge>;
  };

  /**
   * Atomic approval: updates orders/{orderId} status to APPROVED AND grants enrollment
   * inside /users/{userId}/enrollments/{itemId} in a single Firestore batch write.
   */
  const handleApproveAtomic = async (order: OrderRecord) => {
    if (!order.userId || !order.itemId) {
      toast("Order is missing userId or itemId.", "error");
      return;
    }
    setBusy(true);
    try {
      const db = requireDb();
      const batch = writeBatch(db);
      batch.set(
        doc(db, "orders", order.id),
        {
          status: "APPROVED",
          paymentStatus: "VERIFIED",
          verifiedBy: user?.email || "admin",
          verifiedAt: serverTimestamp(),
        },
        { merge: true }
      );
      batch.set(
        doc(db, "users", order.userId, "enrollments", order.itemId),
        {
          itemId: order.itemId,
          itemType: order.itemType || "COURSE",
          title: order.itemTitle || order.itemId,
          progressPercent: 0,
          completedLessonIds: [],
          completedDppIds: [],
          enrolledAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
          grantedByOrderId: order.id,
        },
        { merge: true }
      );
      await batch.commit();
      toast(`Order ${order.orderCode} approved & student enrolled!`);
      setConfirmApprove(null);
      setSelected(null);
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to approve order", "error");
    } finally {
      setBusy(false);
    }
  };

  const handleReject = async (order: OrderRecord) => {
    setBusy(true);
    try {
      const db = requireDb();
      const batch = writeBatch(db);
      batch.set(
        doc(db, "orders", order.id),
        {
          status: "REJECTED",
          paymentStatus: "REJECTED",
          verifiedBy: user?.email || "admin",
          verifiedAt: serverTimestamp(),
        },
        { merge: true }
      );
      await batch.commit();
      toast(`Order ${order.orderCode} rejected.`);
      setConfirmReject(null);
      setSelected(null);
      await onRefresh();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to reject order", "error");
    } finally {
      setBusy(false);
    }
  };

  const handleExportCsv = () => {
    if (filtered.length === 0) {
      toast("No orders to export in current filter.", "info");
      return;
    }
    const headers = [
      "Order Code",
      "Status",
      "Student Name",
      "Student Email",
      "Item Title",
      "Item Type",
      "Payment Method",
      "UTR Number",
      "MRP (INR)",
      "Sale Price (INR)",
      "Discount (INR)",
      "Coupon Code",
      "Final Amount (INR)",
      "Created At",
    ];
    const rows = filtered.map((o) => [
      o.orderCode || o.id,
      o.status,
      o.userName || "",
      o.userEmail || "",
      o.itemTitle || o.itemId,
      o.itemType || "",
      o.paymentMethod || "",
      o.utrNumber || "",
      o.mrpInr ?? 0,
      o.salePriceInr ?? 0,
      o.discountInr ?? 0,
      o.couponCode || "",
      o.finalAmountInr ?? 0,
      formatTimestamp(o.createdAt),
    ]);
    const dateSlug = new Date().toISOString().slice(0, 10);
    exportRowsToCsv(`devsam-orders-${tab.toLowerCase()}-${dateSlug}.csv`, headers, rows);
    toast(`Exported ${filtered.length} order${filtered.length === 1 ? "" : "s"} to CSV`);
  };

  return (
    <div className="space-y-5">
      <SectionHeader
        title="Orders & Manual UPI Verification"
        subtitle="Verify UTR numbers and atomically enroll students into their purchased batch or note."
        action={
          <>
            <Button
              variant="secondary"
              onClick={handleExportCsv}
              disabled={filtered.length === 0}
            >
              <Download className="w-4 h-4" /> Export CSV ({filtered.length})
            </Button>
            <Button variant="secondary" onClick={onRefresh} loading={loading}>
              <RefreshCw className="w-4 h-4" /> Refresh
            </Button>
          </>
        }
      />

      <Card padded={false} className="overflow-hidden">
        <div className="p-4 border-b border-border flex flex-col lg:flex-row gap-3 items-stretch lg:items-center justify-between">
          <div className="flex items-center gap-1.5 flex-wrap">
            {([
              ["PENDING", `Pending (${counts.pending})`],
              ["APPROVED", `Approved (${counts.approved})`],
              ["REJECTED", `Rejected (${counts.rejected})`],
              ["ALL", `All (${orders.length})`],
            ] as const).map(([key, label]) => (
              <button
                key={key}
                onClick={() => setTab(key)}
                className={`h-9 px-3 rounded-lg text-xs font-bold border transition ${
                  tab === key
                    ? "bg-brand-soft text-brand border-brand/25"
                    : "bg-card text-slate border-border-strong hover:bg-well"
                }`}
              >
                {label}
              </button>
            ))}
          </div>

          <div className="flex flex-col sm:flex-row gap-2 w-full lg:w-auto">
            <select
              value={methodFilter}
              onChange={(e) => setMethodFilter(e.target.value as typeof methodFilter)}
              aria-label="Filter by payment method"
              className="h-10 px-3 rounded-input border border-border-strong bg-card text-xs font-bold text-ink"
            >
              <option value="ALL">All Methods</option>
              <option value="UPI_MANUAL">UPI Manual</option>
              <option value="RAZORPAY">Razorpay</option>
            </select>
            <div className="relative w-full lg:w-72">
              <Search className="w-4 h-4 text-muted absolute left-3 top-1/2 -translate-y-1/2" />
              <Input
                placeholder="Search UTR, order code, name..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                className="pl-9 h-10"
              />
            </div>
          </div>
        </div>

        {loading ? (
          <div className="p-8 text-center text-sm text-muted">Loading orders...</div>
        ) : filtered.length === 0 ? (
          <div className="p-6">
            <EmptyState
              icon={<ShoppingBag className="w-6 h-6" />}
              title="No orders in this queue"
              description={
                tab === "PENDING"
                  ? "You are all caught up — no pending UPI verifications right now."
                  : "Try switching tabs or clearing your search query."
              }
            />
          </div>
        ) : (
          <>
            {/* Mobile Card List (zero horizontal scroll on phones) */}
            <div className="md:hidden divide-y divide-border">
              {filtered.map((o) => {
                const canVerify = o.status !== "APPROVED";
                return (
                  <div key={o.id} className="p-4 space-y-2.5">
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <p className="text-sm font-extrabold text-ink truncate">
                          {o.userName || "Student"}
                        </p>
                        <p className="text-xs text-muted truncate">{o.userEmail}</p>
                      </div>
                      <span className="text-base font-extrabold text-ink tabular-nums shrink-0">
                        {formatInr(o.finalAmountInr)}
                      </span>
                    </div>
                    <div className="flex items-center justify-between gap-2 text-xs">
                      <span className="font-bold text-slate truncate">{o.itemTitle || o.itemId}</span>
                      {statusBadge(o.status)}
                    </div>
                    <div className="flex items-center justify-between gap-2 text-[11px] font-mono text-muted">
                      <span className="truncate">UTR: {o.utrNumber || "—"}</span>
                      <span className="shrink-0">{o.orderCode || o.id.slice(0, 8)}</span>
                    </div>
                    <div className="flex items-center gap-2 pt-1">
                      <Button variant="secondary" size="sm" onClick={() => setSelected(o)} className="flex-1">
                        <Eye className="w-3.5 h-3.5" /> Details
                      </Button>
                      {canVerify && (
                        <Button variant="success" size="sm" onClick={() => setConfirmApprove(o)} className="flex-1">
                          <CheckCircle2 className="w-3.5 h-3.5" /> Approve
                        </Button>
                      )}
                      {o.status !== "REJECTED" && o.status !== "APPROVED" && (
                        <Button variant="danger" size="sm" onClick={() => setConfirmReject(o)}>
                          <XCircle className="w-3.5 h-3.5" />
                        </Button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>

            {/* Desktop Table */}
            <div className="hidden md:block overflow-x-auto">
              <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-well/70 border-b border-border text-[11px] font-extrabold uppercase tracking-wider text-muted">
                  <th className="px-4 py-3">Order / UTR</th>
                  <th className="px-4 py-3">Student</th>
                  <th className="px-4 py-3">Item</th>
                  <th className="px-4 py-3">Amount</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Created</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border text-sm">
                {filtered.map((o) => {
                  const canVerify = o.status !== "APPROVED";
                  return (
                    <tr key={o.id} className="hover:bg-canvas/70">
                      <td className="px-4 py-3 whitespace-nowrap">
                        <div className="font-mono text-xs font-extrabold text-ink">
                          {o.orderCode || o.id.slice(0, 10)}
                        </div>
                        <div className="font-mono text-[11px] text-muted">
                          UTR: {o.utrNumber || "—"}
                        </div>
                      </td>
                      <td className="px-4 py-3">
                        <div className="font-bold text-ink truncate max-w-[180px]">
                          {o.userName || "Student"}
                        </div>
                        <div className="text-xs text-muted truncate max-w-[180px]">
                          {o.userEmail}
                        </div>
                      </td>
                      <td className="px-4 py-3">
                        <div className="font-bold text-ink truncate max-w-[200px]">
                          {o.itemTitle || o.itemId}
                        </div>
                        <Badge tone="neutral" className="mt-0.5">
                          {o.itemType}
                        </Badge>
                      </td>
                      <td className="px-4 py-3 whitespace-nowrap tabular-nums">
                        <div className="font-extrabold text-ink">
                          {formatInr(o.finalAmountInr)}
                        </div>
                        {o.couponCode && (
                          <div className="text-[11px] text-success font-bold">
                            {o.couponCode}
                          </div>
                        )}
                      </td>
                      <td className="px-4 py-3 whitespace-nowrap">{statusBadge(o.status)}</td>
                      <td className="px-4 py-3 text-xs text-muted whitespace-nowrap">
                        {formatTimestamp(o.createdAt)}
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex items-center justify-end gap-1.5">
                          <Button variant="secondary" size="sm" onClick={() => setSelected(o)}>
                            <Eye className="w-3.5 h-3.5" />
                          </Button>
                          {canVerify && (
                            <Button
                              variant="success"
                              size="sm"
                              onClick={() => setConfirmApprove(o)}
                            >
                              <CheckCircle2 className="w-3.5 h-3.5" /> Approve
                            </Button>
                          )}
                          {o.status !== "REJECTED" && o.status !== "APPROVED" && (
                            <Button
                              variant="danger"
                              size="sm"
                              onClick={() => setConfirmReject(o)}
                            >
                              <XCircle className="w-3.5 h-3.5" />
                            </Button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          </>
        )}
      </Card>

      <Drawer
        open={!!selected}
        onClose={() => setSelected(null)}
        title={`Order ${selected?.orderCode || selected?.id || ""}`}
        subtitle={selected?.userEmail || ""}
        width="md"
        footer={
          selected && (
            <>
              {selected.status !== "APPROVED" && selected.status !== "REJECTED" && (
                <Button variant="danger" onClick={() => setConfirmReject(selected)}>
                  Reject
                </Button>
              )}
              {selected.status !== "APPROVED" && (
                <Button variant="success" onClick={() => setConfirmApprove(selected)}>
                  <CheckCircle2 className="w-4 h-4" /> Approve & Enroll
                </Button>
              )}
              <Button variant="secondary" onClick={() => setSelected(null)}>
                Close
              </Button>
            </>
          )
        }
      >
        {selected && (
          <div className="space-y-4">
            <div className="flex items-center justify-between p-4 rounded-card bg-canvas border border-border">
              <div>
                <p className="text-xs font-bold text-muted uppercase">Status</p>
                <div className="mt-1">{statusBadge(selected.status)}</div>
              </div>
              <div className="text-right">
                <p className="text-xs font-bold text-muted uppercase">Payable Amount</p>
                <p className="text-2xl font-extrabold text-ink tabular-nums">
                  {formatInr(selected.finalAmountInr)}
                </p>
              </div>
            </div>

            <Card className="space-y-2.5 text-sm">
              <DetailRow label="Student" value={selected.userName || "—"} />
              <DetailRow label="Email" value={selected.userEmail || "—"} />
              <DetailRow label="User ID" value={selected.userId} mono />
              <DetailRow label="Item" value={`${selected.itemTitle} (${selected.itemType})`} />
              <DetailRow label="Item ID" value={selected.itemId} mono />
              <DetailRow label="Payment Method" value={selected.paymentMethod || "UPI"} />
              <div className="flex items-start justify-between gap-4">
                <span className="text-xs font-bold text-muted shrink-0">UTR Number</span>
                <div className="flex items-center gap-2 min-w-0">
                  <span className="text-right text-ink font-semibold break-all font-mono text-xs">
                    {selected.utrNumber || "Not submitted"}
                  </span>
                  {selected.utrNumber && (
                    <button
                      type="button"
                      onClick={() => {
                        navigator.clipboard?.writeText(selected.utrNumber || "");
                        toast("UTR copied!");
                      }}
                      className="text-brand hover:opacity-80 shrink-0"
                      aria-label="Copy UTR"
                    >
                      <Copy className="w-3.5 h-3.5" />
                    </button>
                  )}
                </div>
              </div>
              <DetailRow label="UPI ID Used" value={selected.upiIdUsed || "—"} mono />
              {selected.razorpayPaymentId && (
                <DetailRow label="Razorpay Payment ID" value={selected.razorpayPaymentId} mono />
              )}
              <DetailRow label="Created" value={formatTimestamp(selected.createdAt)} />
            </Card>

            <Card className="space-y-2 text-sm tabular-nums">
              <p className="text-xs font-extrabold uppercase tracking-wider text-muted">
                Price Breakdown
              </p>
              <DetailRow label="MRP" value={formatInr(selected.mrpInr)} />
              <DetailRow label="Sale Price" value={formatInr(selected.salePriceInr)} />
              <DetailRow
                label={`Discount ${selected.couponCode ? `(${selected.couponCode})` : ""}`}
                value={`- ${formatInr(selected.discountInr)}`}
              />
              <div className="pt-2 border-t border-border flex items-center justify-between font-extrabold text-ink">
                <span>Final Paid</span>
                <span>{formatInr(selected.finalAmountInr)}</span>
              </div>
            </Card>
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={!!confirmApprove}
        title="Approve Order & Enroll Student?"
        description={`This atomically marks ${confirmApprove?.orderCode} as APPROVED and unlocks "${confirmApprove?.itemTitle}" for ${confirmApprove?.userName || confirmApprove?.userEmail}.`}
        confirmLabel="Approve & Enroll"
        tone="success"
        loading={busy}
        onCancel={() => setConfirmApprove(null)}
        onConfirm={() => confirmApprove && handleApproveAtomic(confirmApprove)}
      />

      <ConfirmDialog
        open={!!confirmReject}
        title="Reject Order?"
        description={`Mark order ${confirmReject?.orderCode} (UTR: ${confirmReject?.utrNumber || "—"}) as REJECTED?`}
        confirmLabel="Reject Order"
        tone="danger"
        loading={busy}
        onCancel={() => setConfirmReject(null)}
        onConfirm={() => confirmReject && handleReject(confirmReject)}
      />
    </div>
  );
};

const DetailRow: React.FC<{ label: string; value: string; mono?: boolean }> = ({
  label,
  value,
  mono,
}) => (
  <div className="flex items-start justify-between gap-4">
    <span className="text-xs font-bold text-muted shrink-0">{label}</span>
    <span className={`text-right text-ink font-semibold break-all ${mono ? "font-mono text-xs" : ""}`}>
      {value}
    </span>
  </div>
);
