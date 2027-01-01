"use client";

import React, { useCallback, useEffect, useState } from "react";
import { collection, getDocs, onSnapshot, query, where } from "firebase/firestore";
import { AdminProvider, useAdmin } from "../lib/auth";
import { requireDb } from "../lib/firebase";
import type {
  AdminModule,
  AnnouncementItem,
  BatchItem,
  OrderRecord,
  StandaloneNote,
  UserProfile,
} from "../lib/types";
import { AuthGate } from "../components/AuthGate";
import { Shell } from "../components/Shell";
import { ToastViewport } from "../components/ui";
import { DashboardPage } from "./DashboardPage";
import { BatchesPage } from "./BatchesPage";
import { NotesPage } from "./NotesPage";
import { CoursesPage } from "./CoursesPage";
import { AnnouncementsPage } from "./AnnouncementsPage";
import { OrdersPage } from "./OrdersPage";
import { CouponsPage } from "./CouponsPage";
import { GoalsPage } from "./GoalsPage";
import { StudentsPage } from "./StudentsPage";
import { SettingsPage } from "./SettingsPage";

const VALID_MODULES: AdminModule[] = [
  "dashboard",
  "batches",
  "notes",
  "courses",
  "announcements",
  "orders",
  "coupons",
  "students",
  "goals",
  "settings",
];

const AdminWorkspace: React.FC = () => {
  const { status, toast } = useAdmin();
  const [activeModule, setActiveModuleState] = useState<AdminModule>("dashboard");

  useEffect(() => {
    const hash = window.location.hash.replace(/^#/, "") as AdminModule;
    if (VALID_MODULES.includes(hash)) {
      setActiveModuleState(hash);
    }
    const onHash = () => {
      const next = window.location.hash.replace(/^#/, "") as AdminModule;
      if (VALID_MODULES.includes(next)) setActiveModuleState(next);
    };
    window.addEventListener("hashchange", onHash);
    return () => window.removeEventListener("hashchange", onHash);
  }, []);

  const setActiveModule = useCallback((m: AdminModule) => {
    setActiveModuleState(m);
    if (typeof window !== "undefined") {
      window.location.hash = m;
    }
  }, []);

  const [batches, setBatches] = useState<BatchItem[]>([]);
  const [notes, setNotes] = useState<StandaloneNote[]>([]);
  const [announcements, setAnnouncements] = useState<AnnouncementItem[]>([]);
  const [orders, setOrders] = useState<OrderRecord[]>([]);
  const [students, setStudents] = useState<UserProfile[]>([]);
  const [liveClassesCount, setLiveClassesCount] = useState(0);

  const [loadingBatches, setLoadingBatches] = useState(false);
  const [loadingNotes, setLoadingNotes] = useState(false);
  const [loadingAnnouncements, setLoadingAnnouncements] = useState(false);
  const [loadingOrders, setLoadingOrders] = useState(false);
  const [loadingStudents, setLoadingStudents] = useState(false);

  const loadBatchesAndLive = useCallback(async () => {
    setLoadingBatches(true);
    try {
      const db = requireDb();
      const snap = await getDocs(collection(db, "batches"));
      const items = snap.docs.map((d) => {
        const data = d.data() as Partial<BatchItem>;
        return {
          ...data,
          id: d.id,
          title: typeof data.title === "string" && data.title.trim() ? data.title : d.id,
          isEnabled: data.isEnabled !== false,
        } as BatchItem;
      });
      items.sort(
        (a, b) =>
          Number(b.isEnabled !== false) - Number(a.isEnabled !== false) ||
          (a.title || "").localeCompare(b.title || "")
      );
      setBatches(items);

      // Count active LIVE sessions across enabled batches (capped to avoid burst reads)
      const activeSubset = items.filter((b) => b.isEnabled !== false).slice(0, 12);
      const liveCounts = await Promise.all(
        activeSubset.map(async (b) => {
          try {
            const liveSnap = await getDocs(
              query(
                collection(db, "batches", b.id, "live_sessions"),
                where("status", "==", "LIVE")
              )
            );
            return liveSnap.size;
          } catch {
            return 0;
          }
        })
      );
      setLiveClassesCount(liveCounts.reduce((acc, n) => acc + n, 0));
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load batches", "error");
    } finally {
      setLoadingBatches(false);
    }
  }, [toast]);

  const loadNotes = useCallback(async () => {
    setLoadingNotes(true);
    try {
      const db = requireDb();
      const snap = await getDocs(collection(db, "standaloneNotes"));
      const items = snap.docs.map((d) => {
        const data = d.data() as Partial<StandaloneNote>;
        return {
          ...data,
          id: d.id,
          title: typeof data.title === "string" && data.title.trim() ? data.title : d.id,
          isEnabled: data.isEnabled !== false,
        } as StandaloneNote;
      });
      items.sort((a, b) => (a.title || "").localeCompare(b.title || ""));
      setNotes(items);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load notes", "error");
    } finally {
      setLoadingNotes(false);
    }
  }, [toast]);

  const loadAnnouncements = useCallback(async () => {
    setLoadingAnnouncements(true);
    try {
      const db = requireDb();
      const snap = await getDocs(collection(db, "announcements"));
      const items = snap.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<AnnouncementItem, "id">),
      }));
      setAnnouncements(items);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load announcements", "error");
    } finally {
      setLoadingAnnouncements(false);
    }
  }, [toast]);

  const loadOrdersOnce = useCallback(async () => {
    setLoadingOrders(true);
    try {
      const db = requireDb();
      const snap = await getDocs(collection(db, "orders"));
      const items = snap.docs.map((d) => ({
        id: d.id,
        ...(d.data() as Omit<OrderRecord, "id">),
      }));
      items.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      setOrders(items);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load orders", "error");
    } finally {
      setLoadingOrders(false);
    }
  }, [toast]);

  const loadStudents = useCallback(async () => {
    setLoadingStudents(true);
    try {
      const db = requireDb();
      const snap = await getDocs(collection(db, "users"));
      const items = snap.docs.map((d) => ({
        id: d.id,
        userId: d.id,
        ...(d.data() as Omit<UserProfile, "id" | "userId">),
      }));
      items.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
      setStudents(items);
    } catch (err) {
      toast(err instanceof Error ? err.message : "Failed to load students", "error");
    } finally {
      setLoadingStudents(false);
    }
  }, [toast]);

  // Hydrate collections once admin is authorized + subscribe to orders in real time
  useEffect(() => {
    if (status !== "authorized") return;

    void loadBatchesAndLive();
    void loadNotes();
    void loadAnnouncements();
    void loadStudents();

    setLoadingOrders(true);
    const db = requireDb();
    const unsubOrders = onSnapshot(
      collection(db, "orders"),
      (snap) => {
        const items = snap.docs.map((d) => ({
          id: d.id,
          ...(d.data() as Omit<OrderRecord, "id">),
        }));
        items.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
        setOrders(items);
        setLoadingOrders(false);
      },
      (err) => {
        toast(err.message || "Real-time orders sync failed", "error");
        setLoadingOrders(false);
      }
    );

    return () => unsubOrders();
  }, [status, loadBatchesAndLive, loadNotes, loadAnnouncements, loadStudents, toast]);

  const pendingOrdersCount = orders.filter(
    (o) => o.status === "PENDING_VERIFICATION" || o.status === "PAYMENT_PENDING"
  ).length;

  return (
    <Shell
      activeModule={activeModule}
      onSelect={setActiveModule}
      pendingOrdersCount={pendingOrdersCount}
      liveClassesCount={liveClassesCount}
    >
      {activeModule === "dashboard" && (
        <DashboardPage
          batches={batches}
          notes={notes}
          announcements={announcements}
          orders={orders}
          students={students}
          liveClassesCount={liveClassesCount}
          onNavigate={setActiveModule}
        />
      )}
      {activeModule === "batches" && (
        <BatchesPage
          batches={batches}
          loading={loadingBatches}
          onRefresh={loadBatchesAndLive}
        />
      )}
      {activeModule === "notes" && (
        <NotesPage notes={notes} loading={loadingNotes} onRefresh={loadNotes} />
      )}
      {activeModule === "courses" && <CoursesPage />}
      {activeModule === "announcements" && (
        <AnnouncementsPage
          announcements={announcements}
          batches={batches}
          loading={loadingAnnouncements}
          onRefresh={loadAnnouncements}
        />
      )}
      {activeModule === "orders" && (
        <OrdersPage orders={orders} loading={loadingOrders} onRefresh={loadOrdersOnce} />
      )}
      {activeModule === "coupons" && <CouponsPage />}
      {activeModule === "goals" && <GoalsPage />}
      {activeModule === "students" && (
        <StudentsPage
          students={students}
          batches={batches}
          notes={notes}
          loading={loadingStudents}
        />
      )}
      {activeModule === "settings" && <SettingsPage />}
    </Shell>
  );
};

const RootWithToasts: React.FC = () => {
  const { toasts, dismissToast } = useAdmin();
  return (
    <>
      <AuthGate>
        <AdminWorkspace />
      </AuthGate>
      <ToastViewport toasts={toasts} onDismiss={dismissToast} />
    </>
  );
};

export default function App() {
  return (
    <AdminProvider>
      <RootWithToasts />
    </AdminProvider>
  );
}
