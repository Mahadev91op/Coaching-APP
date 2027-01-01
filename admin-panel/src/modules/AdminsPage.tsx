import React, { useEffect, useState } from "react";
import { ShieldCheck, Plus, Trash2, Lock } from "lucide-react";
import { collection, deleteDoc, doc, getDocs, setDoc } from "firebase/firestore";
import { requireDb, SUPER_ADMIN_EMAIL } from "../lib/firebase";
import { useAdmin } from "../lib/auth";
import type { AdminUserRecord } from "../lib/types";
import { formatIstDateTime } from "../lib/utils";
import {
  Badge,
  Button,
  Card,
  ConfirmDialog,
  Field,
  Input,
  SectionHeader,
  Select,
  Switch,
} from "../components/ui";

export const AdminsPage: React.FC = () => {
  const { role, user, toast } = useAdmin();
  const isSuper = role === "SUPER_ADMIN";

  const [admins, setAdmins] = useState<AdminUserRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [emailInput, setEmailInput] = useState("");
  const [nameInput, setNameInput] = useState("");
  const [roleInput, setRoleInput] = useState<"EDITOR" | "SUPER_ADMIN">("EDITOR");
  const [saving, setSaving] = useState(false);
  const [removeTarget, setRemoveTarget] = useState<AdminUserRecord | null>(null);

  const loadAdmins = async () => {
    setLoading(true);
    try {
      const db = requireDb();
      const snap = await getDocs(collection(db, "admins"));
      const rows = snap.docs.map((d) => ({
        email: d.id,
        ...(d.data() as Omit<AdminUserRecord, "email">),
      }));
      rows.sort((a, b) => a.email.localeCompare(b.email));
      setAdmins(rows);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load admin allowlist", "error");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadAdmins();
  }, []);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!isSuper) return;
    const email = emailInput.trim().toLowerCase();
    if (!email || !email.includes("@")) {
      toast("Enter a valid Google email address.", "error");
      return;
    }
    setSaving(true);
    try {
      const db = requireDb();
      await setDoc(
        doc(db, "admins", email),
        {
          email,
          displayName: nameInput.trim() || email.split("@")[0],
          role: roleInput,
          isActive: true,
          addedBy: user?.email || SUPER_ADMIN_EMAIL,
          addedAtMillis: Date.now(),
        },
        { merge: true }
      );
      toast(`Added ${email} to admin allowlist!`);
      setEmailInput("");
      setNameInput("");
      setRoleInput("EDITOR");
      await loadAdmins();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to add admin", "error");
    } finally {
      setSaving(false);
    }
  };

  const handleToggleActive = async (item: AdminUserRecord) => {
    if (!isSuper || item.email === SUPER_ADMIN_EMAIL) return;
    try {
      const db = requireDb();
      await setDoc(doc(db, "admins", item.email), { isActive: !item.isActive }, { merge: true });
      toast(item.isActive ? `Paused access for ${item.email}` : `Activated ${item.email}`);
      await loadAdmins();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to update admin", "error");
    }
  };

  const handleRemove = async () => {
    if (!removeTarget || !isSuper || removeTarget.email === SUPER_ADMIN_EMAIL) return;
    setSaving(true);
    try {
      const db = requireDb();
      await deleteDoc(doc(db, "admins", removeTarget.email));
      toast(`Removed ${removeTarget.email} from allowlist`);
      setRemoveTarget(null);
      await loadAdmins();
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to remove admin", "error");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-5 max-w-4xl">
      <SectionHeader
        title="Admin Allowlist"
        subtitle="Only verified Google accounts listed here (or the bootstrap Super Admin) can access this CMS."
      />

      {!isSuper && (
        <Card className="border-warning/30 bg-warning-soft flex items-start gap-2.5 text-sm text-warning">
          <Lock className="w-4 h-4 shrink-0 mt-0.5" />
          <p className="font-semibold">
            Read-only view. Only the Super Admin ({SUPER_ADMIN_EMAIL}) can add, pause, or remove delegated editors.
          </p>
        </Card>
      )}

      {/* Bootstrap Super Admin card */}
      <Card className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-brand/30 bg-brand-soft/40">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-input bg-brand text-white flex items-center justify-center shrink-0">
            <ShieldCheck className="w-5 h-5" />
          </div>
          <div>
            <p className="text-sm font-extrabold text-ink">{SUPER_ADMIN_EMAIL}</p>
            <p className="text-xs text-slate">
              Bootstrap Owner • Always authorized in Firestore rules (cannot be removed)
            </p>
          </div>
        </div>
        <Badge tone="brand">Super Admin</Badge>
      </Card>

      {isSuper && (
        <Card>
          <h2 className="text-base font-extrabold text-ink mb-3">Add Delegated Admin / Editor</h2>
          <form onSubmit={handleAdd} className="grid grid-cols-1 md:grid-cols-4 gap-3 items-end">
            <Field label="Google Email" required className="md:col-span-2">
              <Input
                type="email"
                value={emailInput}
                onChange={(e) => setEmailInput(e.target.value)}
                placeholder="teacher@gmail.com"
                required
              />
            </Field>
            <Field label="Name">
              <Input
                value={nameInput}
                onChange={(e) => setNameInput(e.target.value)}
                placeholder="Faculty Name"
              />
            </Field>
            <Field label="Role">
              <Select
                value={roleInput}
                onChange={(e) => setRoleInput(e.target.value as "EDITOR" | "SUPER_ADMIN")}
              >
                <option value="EDITOR">Editor</option>
                <option value="SUPER_ADMIN">Super Admin</option>
              </Select>
            </Field>
            <div className="md:col-span-4 pt-1">
              <Button type="submit" variant="primary" loading={saving}>
                <Plus className="w-4 h-4" /> Authorize Email
              </Button>
            </div>
          </form>
        </Card>
      )}

      <Card padded={false} className="overflow-hidden">
        <div className="px-4 py-3 border-b border-border flex items-center justify-between">
          <h3 className="text-sm font-extrabold text-ink">
            Delegated Admins ({admins.length})
          </h3>
        </div>
        {loading ? (
          <div className="p-8 text-center text-sm text-muted">Loading allowlist…</div>
        ) : admins.length === 0 ? (
          <div className="p-8 text-center text-sm text-muted">
            No extra admins added yet. Only the bootstrap Super Admin currently has access.
          </div>
        ) : (
          <div className="divide-y divide-border">
            {admins.map((a) => (
              <div
                key={a.email}
                className="px-4 py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <p className="text-sm font-extrabold text-ink">{a.displayName || a.email}</p>
                    <Badge tone={a.role === "SUPER_ADMIN" ? "brand" : "success"}>
                      {a.role === "SUPER_ADMIN" ? "Super Admin" : "Editor"}
                    </Badge>
                    {!a.isActive && <Badge tone="warning">Paused</Badge>}
                  </div>
                  <p className="text-xs text-muted mt-0.5">
                    {a.email} • Added {formatIstDateTime(a.addedAtMillis)}
                  </p>
                </div>

                {isSuper && a.email !== SUPER_ADMIN_EMAIL && (
                  <div className="flex items-center gap-2 shrink-0">
                    <Switch checked={a.isActive} onChange={() => handleToggleActive(a)} />
                    <Button variant="danger" size="sm" onClick={() => setRemoveTarget(a)}>
                      <Trash2 className="w-3.5 h-3.5" />
                    </Button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </Card>

      <ConfirmDialog
        open={!!removeTarget}
        title="Revoke Admin Access?"
        description={`Remove ${removeTarget?.email} from the allowlist? They will immediately lose CMS access.`}
        confirmLabel="Revoke Access"
        tone="danger"
        loading={saving}
        onCancel={() => setRemoveTarget(null)}
        onConfirm={handleRemove}
      />
    </div>
  );
};
