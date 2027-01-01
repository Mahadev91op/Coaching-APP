import React, { useEffect, useState } from "react";
import { Plus, Tag, Trash2, Pencil, Save, Gift } from "lucide-react";
import { collection, deleteDoc, doc, getDoc, getDocs, setDoc } from "firebase/firestore";
import { requireDb } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { CouponItem, ReferralConfig, ReferralRecord } from "../lib/types";
import { formatInr, formatTimestamp } from "../lib/utils";
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  Drawer,
  EmptyState,
  Field,
  Input,
  SectionHeader,
  Switch,
  Textarea,
} from "../components/ui";

const DEFAULT_REFERRAL_CONFIG: ReferralConfig = {
  isEnabled: true,
  discountPercent: 10,
  maxDiscountInr: 200,
  minOrderInr: 99,
  promoCode: "DEVSAM10",
  headline: "Invite friends & earn extra discount",
  description: "Share your referral code with classmates for instant savings.",
  rewardNote: "Applied automatically at checkout.",
};

function emptyCoupon(): CouponItem {
  return {
    code: "",
    discountPercent: 10,
    flatDiscountInr: 0,
    minOrderInr: 0,
    isActive: true,
    description: "",
  };
}

export const CouponsPage: React.FC = () => {
  const { toast } = useAdmin();
  const [tab, setTab] = useState<"coupons" | "referral" | "codes">("coupons");
  const [coupons, setCoupons] = useState<CouponItem[]>([]);
  const [referrals, setReferrals] = useState<ReferralRecord[]>([]);
  const [refConfig, setRefConfig] = useState<ReferralConfig>(DEFAULT_REFERRAL_CONFIG);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [editing, setEditing] = useState<CouponItem | null>(null);
  const [isNew, setIsNew] = useState(false);
  const [deleteCoupon, setDeleteCoupon] = useState<CouponItem | null>(null);
  const [deleteReferral, setDeleteReferral] = useState<ReferralRecord | null>(null);

  const loadAll = async () => {
    setLoading(true);
    try {
      const db = requireDb();
      const [cSnap, rCfgSnap, rSnap] = await Promise.all([
        getDocs(collection(db, "coupons")),
        getDoc(doc(db, "referral_config", "main")),
        getDocs(collection(db, "referrals")),
      ]);
      setCoupons(
        cSnap.docs
          .map((d) => ({ code: d.id, ...(d.data() as Omit<CouponItem, "code">) }))
          .sort((a, b) => (a.code || "").localeCompare(b.code || ""))
      );
      if (rCfgSnap.exists()) {
        setRefConfig({ ...DEFAULT_REFERRAL_CONFIG, ...(rCfgSnap.data() as Partial<ReferralConfig>) });
      }
      setReferrals(
        rSnap.docs
          .map((d) => ({ code: d.id, ...(d.data() as Omit<ReferralRecord, "code">) }))
          .sort((a, b) => (b.usageCount || 0) - (a.usageCount || 0))
      );
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load coupons & referrals", "error");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  const handleSaveCoupon = async () => {
    if (!editing) return;
    const code = editing.code.trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");
    if (!code) {
      toast("Coupon code is required (letters, numbers, _ or -).", "error");
      return;
    }
    const payload: CouponItem = {
      code,
      discountPercent: Math.min(100, Math.max(0, Number(editing.discountPercent) || 0)),
      flatDiscountInr: Math.max(0, Number(editing.flatDiscountInr) || 0),
      minOrderInr: Math.max(0, Number(editing.minOrderInr) || 0),
      isActive: !!editing.isActive,
      description: editing.description.trim(),
    };
    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(doc(db, "coupons", code), payload, { merge: true });
      toast(isNew ? `Coupon ${code} created` : `Coupon ${code} updated`);
      setEditing(null);
      await loadAll();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to save coupon", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleToggleCoupon = async (c: CouponItem) => {
    try {
      const db = requireDb();
      await setDoc(doc(db, "coupons", c.code), { isActive: !c.isActive }, { merge: true });
      toast(c.isActive ? `Coupon ${c.code} paused` : `Coupon ${c.code} activated`);
      await loadAll();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to toggle coupon", "error");
    }
  };

  const handleDeleteCoupon = async () => {
    if (!deleteCoupon) return;
    setSaving(true);
    try {
      const db = requireDb();
      await deleteDoc(doc(db, "coupons", deleteCoupon.code));
      toast(`Coupon ${deleteCoupon.code} deleted`);
      setDeleteCoupon(null);
      await loadAll();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to delete coupon", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleSaveReferralConfig = async () => {
    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(
        doc(db, "referral_config", "main"),
        {
          ...refConfig,
          discountPercent: Math.min(100, Math.max(0, Number(refConfig.discountPercent) || 0)),
          maxDiscountInr: Math.max(0, Number(refConfig.maxDiscountInr) || 0),
          minOrderInr: Math.max(0, Number(refConfig.minOrderInr) || 0),
          promoCode: refConfig.promoCode.trim().toUpperCase(),
        },
        { merge: true }
      );
      toast("Referral config saved!");
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to save referral settings", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteReferral = async () => {
    if (!deleteReferral) return;
    setSaving(true);
    try {
      const db = requireDb();
      await deleteDoc(doc(db, "referrals", deleteReferral.code));
      toast(`Referral code ${deleteReferral.code} removed`);
      setDeleteReferral(null);
      await loadAll();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to delete referral code", "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-5">
      <SectionHeader
        title="Coupons & Referrals"
        subtitle="Manage promo codes, referral campaign rules, and student referral usage."
        action={
          tab === "coupons" ? (
            <Button
              variant="primary"
              onClick={() => {
                setEditing(emptyCoupon());
                setIsNew(true);
              }}
            >
              <Plus className="w-4 h-4" /> New Coupon
            </Button>
          ) : tab === "referral" ? (
            <Button variant="primary" onClick={handleSaveReferralConfig} loading={saving}>
              <Save className="w-4 h-4" /> Save Config
            </Button>
          ) : null
        }
      />

      <div className="flex items-center gap-2 flex-wrap">
        {([
          ["coupons", `Coupons (${coupons.length})`],
          ["referral", "Referral Settings"],
          ["codes", `Student Codes (${referrals.length})`],
        ] as const).map(([id, label]) => (
          <button
            key={id}
            onClick={() => setTab(id)}
            className={`h-10 px-4 rounded-input text-xs font-extrabold border transition ${
              tab === id
                ? "bg-ink text-card border-ink"
                : "bg-card text-slate border-border-strong hover:bg-well"
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {loading ? (
        <Card className="py-10 text-center text-sm text-muted">Loading promotions…</Card>
      ) : tab === "coupons" ? (
        coupons.length === 0 ? (
          <EmptyState
            icon={<Tag className="w-6 h-6" />}
            title="No coupons created"
            description="Add percent or flat INR discount codes for batch and note checkouts."
            action={
              <Button
                variant="primary"
                onClick={() => {
                  setEditing(emptyCoupon());
                  setIsNew(true);
                }}
              >
                <Plus className="w-4 h-4" /> Create Coupon
              </Button>
            }
          />
        ) : (
          <Card padded={false} className="overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="bg-well/70 border-b border-border text-[11px] font-extrabold uppercase tracking-wider text-muted">
                    <th className="px-4 py-3">Code</th>
                    <th className="px-4 py-3">Discount</th>
                    <th className="px-4 py-3">Min Order</th>
                    <th className="px-4 py-3">Description</th>
                    <th className="px-4 py-3">Active</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border text-sm">
                  {coupons.map((c) => (
                    <tr key={c.code} className="hover:bg-canvas/70">
                      <td className="px-4 py-3 font-mono font-extrabold text-brand">{c.code}</td>
                      <td className="px-4 py-3 font-bold text-ink tabular-nums">
                        {c.discountPercent > 0 ? `${c.discountPercent}% OFF` : ""}
                        {c.discountPercent > 0 && c.flatDiscountInr > 0 ? " + " : ""}
                        {c.flatDiscountInr > 0 ? `${formatInr(c.flatDiscountInr)} OFF` : ""}
                        {c.discountPercent === 0 && c.flatDiscountInr === 0 ? "—" : ""}
                      </td>
                      <td className="px-4 py-3 text-slate tabular-nums">
                        {formatInr(c.minOrderInr)}
                      </td>
                      <td className="px-4 py-3 text-slate max-w-xs truncate">
                        {c.description || "—"}
                      </td>
                      <td className="px-4 py-3">
                        <Switch checked={c.isActive} onChange={() => handleToggleCoupon(c)} />
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex items-center justify-end gap-1.5">
                          <Button
                            variant="secondary"
                            size="sm"
                            onClick={() => {
                              setEditing({ ...c });
                              setIsNew(false);
                            }}
                          >
                            <Pencil className="w-3.5 h-3.5" /> Edit
                          </Button>
                          <Button variant="danger" size="sm" onClick={() => setDeleteCoupon(c)}>
                            <Trash2 className="w-3.5 h-3.5" />
                          </Button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        )
      ) : tab === "referral" ? (
        <Card className="max-w-2xl space-y-5">
          <div className="flex items-center gap-3 pb-3 border-b border-border">
            <div className="w-10 h-10 rounded-input bg-brand-soft text-brand flex items-center justify-center">
              <Gift className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-extrabold text-ink">Global Referral Program</h2>
              <p className="text-xs text-muted">Saved in referral_config/main</p>
            </div>
          </div>

          <Switch
            checked={refConfig.isEnabled}
            onChange={(v) => setRefConfig({ ...refConfig, isEnabled: v })}
            label="Enable Referral Discounts"
            description="Show refer & earn banner and allow referral codes at checkout"
          />

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Field label="Discount (%)">
              <Input
                type="number"
                min={0}
                max={100}
                value={refConfig.discountPercent}
                onChange={(e) =>
                  setRefConfig({ ...refConfig, discountPercent: Number(e.target.value) })
                }
              />
            </Field>
            <Field label="Max Discount (₹)">
              <Input
                type="number"
                min={0}
                value={refConfig.maxDiscountInr}
                onChange={(e) =>
                  setRefConfig({ ...refConfig, maxDiscountInr: Number(e.target.value) })
                }
              />
            </Field>
            <Field label="Min Order (₹)">
              <Input
                type="number"
                min={0}
                value={refConfig.minOrderInr}
                onChange={(e) =>
                  setRefConfig({ ...refConfig, minOrderInr: Number(e.target.value) })
                }
              />
            </Field>
          </div>

          <Field label="Featured Promo Code">
            <Input
              value={refConfig.promoCode}
              onChange={(e) => setRefConfig({ ...refConfig, promoCode: e.target.value })}
              className="font-mono uppercase"
            />
          </Field>

          <Field label="Headline">
            <Input
              value={refConfig.headline}
              onChange={(e) => setRefConfig({ ...refConfig, headline: e.target.value })}
            />
          </Field>

          <Field label="Description">
            <Textarea
              rows={3}
              value={refConfig.description}
              onChange={(e) => setRefConfig({ ...refConfig, description: e.target.value })}
            />
          </Field>

          <Field label="Reward Note">
            <Input
              value={refConfig.rewardNote}
              onChange={(e) => setRefConfig({ ...refConfig, rewardNote: e.target.value })}
            />
          </Field>

          <div className="pt-2">
            <Button variant="primary" onClick={handleSaveReferralConfig} loading={saving}>
              <Save className="w-4 h-4" /> Save Referral Settings
            </Button>
          </div>
        </Card>
      ) : referrals.length === 0 ? (
        <EmptyState
          icon={<Gift className="w-6 h-6" />}
          title="No referral codes generated yet"
          description="Student referral codes created in the Android app will appear here."
        />
      ) : (
        <Card padded={false} className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-well/70 border-b border-border text-[11px] font-extrabold uppercase tracking-wider text-muted">
                  <th className="px-4 py-3">Code</th>
                  <th className="px-4 py-3">Owner</th>
                  <th className="px-4 py-3">Discount</th>
                  <th className="px-4 py-3">Uses</th>
                  <th className="px-4 py-3">Created</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border text-sm">
                {referrals.map((r) => (
                  <tr key={r.code} className="hover:bg-canvas/70">
                    <td className="px-4 py-3 font-mono font-extrabold text-ink">{r.code}</td>
                    <td className="px-4 py-3">
                      <div className="font-bold text-ink">{r.ownerName || "Student"}</div>
                      <div className="text-[11px] font-mono text-muted">{r.ownerUserId}</div>
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone="success">{r.discountPercent}%</Badge>
                    </td>
                    <td className="px-4 py-3 font-extrabold text-ink tabular-nums">
                      {r.usageCount || 0}
                    </td>
                    <td className="px-4 py-3 text-xs text-muted">{formatTimestamp(r.createdAt)}</td>
                    <td className="px-4 py-3 text-right">
                      <Button variant="danger" size="sm" onClick={() => setDeleteReferral(r)}>
                        <Trash2 className="w-3.5 h-3.5" />
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      <Drawer
        open={!!editing}
        onClose={() => setEditing(null)}
        title={isNew ? "Create Coupon" : `Edit Coupon: ${editing?.code}`}
        subtitle="Writes to coupons/{CODE}"
        width="md"
        footer={
          <>
            <Button variant="secondary" onClick={() => setEditing(null)} disabled={saving}>
              Cancel
            </Button>
            <Button variant="primary" onClick={handleSaveCoupon} loading={saving}>
              Save Coupon
            </Button>
          </>
        }
      >
        {editing && (
          <div className="space-y-4">
            <Field label="Coupon Code" required hint="Uppercase letters, numbers, _ or -">
              <Input
                value={editing.code}
                disabled={!isNew}
                onChange={(e) => setEditing({ ...editing, code: e.target.value.toUpperCase() })}
                placeholder="JEET20"
                className="font-mono uppercase"
              />
            </Field>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <Field label="Percent (%)">
                <Input
                  type="number"
                  min={0}
                  max={100}
                  value={editing.discountPercent}
                  onChange={(e) =>
                    setEditing({ ...editing, discountPercent: Number(e.target.value) })
                  }
                />
              </Field>
              <Field label="Flat OFF (₹)">
                <Input
                  type="number"
                  min={0}
                  value={editing.flatDiscountInr}
                  onChange={(e) =>
                    setEditing({ ...editing, flatDiscountInr: Number(e.target.value) })
                  }
                />
              </Field>
              <Field label="Min Order (₹)">
                <Input
                  type="number"
                  min={0}
                  value={editing.minOrderInr}
                  onChange={(e) => setEditing({ ...editing, minOrderInr: Number(e.target.value) })}
                />
              </Field>
            </div>
            <Field label="Description">
              <Textarea
                rows={3}
                value={editing.description}
                onChange={(e) => setEditing({ ...editing, description: e.target.value })}
                placeholder="Special Board Exam discount for Class 12 students"
              />
            </Field>
            <Switch
              checked={editing.isActive}
              onChange={(v) => setEditing({ ...editing, isActive: v })}
              label="Coupon Active"
              description="Allow students to apply this code immediately"
            />
          </div>
        )}
      </Drawer>

      <ConfirmDialog
        open={!!deleteCoupon}
        title="Delete Coupon?"
        description={`Delete promo code "${deleteCoupon?.code}"?`}
        confirmLabel="Delete"
        tone="danger"
        loading={saving}
        onCancel={() => setDeleteCoupon(null)}
        onConfirm={handleDeleteCoupon}
      />

      <ConfirmDialog
        open={!!deleteReferral}
        title="Delete Referral Code?"
        description={`Delete student referral code "${deleteReferral?.code}"?`}
        confirmLabel="Delete"
        tone="danger"
        loading={saving}
        onCancel={() => setDeleteReferral(null)}
        onConfirm={handleDeleteReferral}
      />
    </div>
  );
};
