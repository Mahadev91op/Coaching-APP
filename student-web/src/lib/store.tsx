"use client";

import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
} from "react";
import {
  onAuthStateChanged,
  signInWithPopup,
  signOut,
  type User,
} from "firebase/auth";
import {
  collection,
  doc,
  getDoc,
  onSnapshot,
  serverTimestamp,
  setDoc,
} from "firebase/firestore";
import {
  getClientAuth,
  getClientDb,
  googleProvider,
  isFirebaseConfigured,
} from "./firebase";
import type {
  BookmarkRecord,
  CategoryOption,
  EnrollmentRecord,
  GoalCatalog,
  OrderRecord,
  UserProfile,
} from "./types";
import { buildReferralCode, normalizeCategory, todayIstDateKey } from "./utils";

export interface ToastMessage {
  id: string;
  kind: "success" | "error" | "info";
  text: string;
}

export interface AuthModalError {
  code: string;
  message: string;
  hostname?: string;
}

interface AppContextValue {
  user: User | null;
  profile: UserProfile | null;
  authLoading: boolean;
  isConfigured: boolean;
  enrollments: EnrollmentRecord[];
  bookmarks: BookmarkRecord[];
  orders: OrderRecord[];
  goalCatalog: GoalCatalog | null;
  selectedCategory: CategoryOption;
  selectedGoalLabel: string | null;
  preferredLanguage: "en" | "hi";
  isDark: boolean;
  toggleTheme: () => void;
  setGoal: (category: CategoryOption, label?: string | null) => Promise<void>;
  setPreferredLanguage: (lang: "en" | "hi") => Promise<void>;
  openAuthModal: (reason?: string, onAfterLogin?: () => void) => void;
  closeAuthModal: () => void;
  authModalOpen: boolean;
  authModalReason: string;
  authModalError: AuthModalError | null;
  goalModalOpen: boolean;
  setGoalModalOpen: (open: boolean) => void;
  signInWithGoogle: () => Promise<boolean>;
  logout: () => Promise<void>;
  isEnrolled: (itemId: string) => boolean;
  getEnrollment: (itemId: string) => EnrollmentRecord | undefined;
  isBookmarked: (noteId: string) => boolean;
  toggleBookmark: (payload: {
    noteId: string;
    title: string;
    subject: string;
    itemType?: "NOTE" | "BATCH";
    subtitle?: string;
    bannerUrl?: string;
  }) => Promise<void>;
  toasts: ToastMessage[];
  toast: (text: string, kind?: ToastMessage["kind"]) => void;
  dismissToast: (id: string) => void;
}

const AppContext = createContext<AppContextValue | null>(null);

const LS_THEME = "devsam_student_theme";
const LS_GOAL_CAT = "devsam_student_goal_cat";
const LS_GOAL_LABEL = "devsam_student_goal_label";
const LS_LANG = "devsam_student_lang";

export const AppProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [user, setUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [authLoading, setAuthLoading] = useState(isFirebaseConfigured);
  const [enrollments, setEnrollments] = useState<EnrollmentRecord[]>([]);
  const [bookmarks, setBookmarks] = useState<BookmarkRecord[]>([]);
  const [orders, setOrders] = useState<OrderRecord[]>([]);
  const [goalCatalog, setGoalCatalog] = useState<GoalCatalog | null>(null);

  const [selectedCategory, setSelectedCategory] = useState<CategoryOption>("All");
  const [selectedGoalLabel, setSelectedGoalLabel] = useState<string | null>(null);
  const [preferredLanguage, setPreferredLanguageState] = useState<"en" | "hi">("hi");
  const [isDark, setIsDark] = useState(false);

  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [authModalReason, setAuthModalReason] = useState("");
  const [authModalError, setAuthModalError] = useState<AuthModalError | null>(null);
  const [afterLoginCb, setAfterLoginCb] = useState<(() => void) | null>(null);
  const [goalModalOpen, setGoalModalOpen] = useState(false);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const toast = useCallback(
    (text: string, kind: ToastMessage["kind"] = "success") => {
      const id = `${Date.now()}_${Math.random().toString(36).slice(2, 6)}`;
      setToasts((prev) => [...prev.slice(-3), { id, kind, text }]);
      window.setTimeout(() => dismissToast(id), 3600);
    },
    [dismissToast]
  );

  // Hydrate persisted client theme & guest goal
  useEffect(() => {
    try {
      const savedTheme = localStorage.getItem(LS_THEME);
      if (savedTheme === "dark") {
        setIsDark(true);
        document.documentElement.classList.add("dark");
      }
      const savedCat = localStorage.getItem(LS_GOAL_CAT);
      if (savedCat) setSelectedCategory(normalizeCategory(savedCat));
      const savedLabel = localStorage.getItem(LS_GOAL_LABEL);
      if (savedLabel) setSelectedGoalLabel(savedLabel);
      const savedLang = localStorage.getItem(LS_LANG);
      if (savedLang === "en" || savedLang === "hi") setPreferredLanguageState(savedLang);
    } catch {
      // ignore storage errors
    }
  }, []);

  const toggleTheme = useCallback(() => {
    setIsDark((prev) => {
      const next = !prev;
      if (next) document.documentElement.classList.add("dark");
      else document.documentElement.classList.remove("dark");
      try {
        localStorage.setItem(LS_THEME, next ? "dark" : "light");
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  // Load public goal catalog once
  useEffect(() => {
    const db = getClientDb();
    if (!db) return;
    getDoc(doc(db, "goal_catalog", "main"))
      .then((snap) => {
        if (snap.exists()) setGoalCatalog(snap.data() as GoalCatalog);
      })
      .catch(() => {
        // silent fallback to default category pills
      });
  }, []);

  // Sync Firebase Auth + user profile/streak
  useEffect(() => {
    const auth = getClientAuth();
    const db = getClientDb();
    if (!auth || !db) {
      setAuthLoading(false);
      return;
    }

    const unsub = onAuthStateChanged(auth, async (current) => {
      setUser(current);
      if (!current) {
        setProfile(null);
        setEnrollments([]);
        setBookmarks([]);
        setOrders([]);
        setAuthLoading(false);
        return;
      }

      try {
        const userRef = doc(db, "users", current.uid);
        const snap = await getDoc(userRef);
        const todayKey = todayIstDateKey();

        if (!snap.exists()) {
          const guestCat = normalizeCategory(
            typeof window !== "undefined" ? localStorage.getItem(LS_GOAL_CAT) : "All"
          );
          const guestLabel =
            typeof window !== "undefined" ? localStorage.getItem(LS_GOAL_LABEL) : null;
          const displayName = (current.displayName || "Student").trim().slice(0, 80);
          const email = (current.email || "student@devsamacademy.in").trim().slice(0, 120);
          const newProfile: Record<string, unknown> = {
            userId: current.uid,
            displayName,
            email,
            photoUrl: current.photoURL || null,
            preferredLanguage: "hi",
            selectedCategory: guestCat,
            selectedGoalPath: guestLabel ? [guestLabel] : [],
            selectedGoalLabel: guestLabel ? guestLabel.slice(0, 120) : null,
            notificationConsent: false,
            streakDays: 1,
            lastActiveDateIst: todayKey,
            referralCode: buildReferralCode(displayName, current.uid),
            referralDiscountAvailable: true,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          };
          await setDoc(userRef, newProfile);
          const fresh = await getDoc(userRef);
          if (fresh.exists()) {
            const p = fresh.data() as UserProfile;
            setProfile(p);
            setSelectedCategory(normalizeCategory(p.selectedCategory));
            setSelectedGoalLabel(p.selectedGoalLabel || null);
            if (p.preferredLanguage === "en" || p.preferredLanguage === "hi") {
              setPreferredLanguageState(p.preferredLanguage);
            }
          }
        } else {
          const existing = snap.data() as UserProfile;
          // Lightweight daily IST streak bump when visiting on a new day
          if (existing.lastActiveDateIst !== todayKey) {
            const yesterday = new Date(Date.now() - 86_400_000);
            const yesterdayKey = new Intl.DateTimeFormat("en-CA", {
              timeZone: "Asia/Kolkata",
              year: "numeric",
              month: "2-digit",
              day: "2-digit",
            }).format(yesterday);
            const nextStreak =
              existing.lastActiveDateIst === yesterdayKey
                ? Math.min(36500, (existing.streakDays || 0) + 1)
                : 1;
            await setDoc(
              userRef,
              {
                streakDays: nextStreak,
                lastActiveDateIst: todayKey,
                updatedAt: serverTimestamp(),
              },
              { merge: true }
            );
            setProfile({ ...existing, streakDays: nextStreak, lastActiveDateIst: todayKey });
          } else {
            setProfile(existing);
          }
          setSelectedCategory(normalizeCategory(existing.selectedCategory));
          setSelectedGoalLabel(existing.selectedGoalLabel || null);
          if (existing.preferredLanguage === "en" || existing.preferredLanguage === "hi") {
            setPreferredLanguageState(existing.preferredLanguage);
          }
        }
      } catch (err) {
        console.warn("Could not hydrate user profile:", err);
      } finally {
        setAuthLoading(false);
      }
    });

    return () => unsub();
  }, []);

  // Real-time owner-isolated listeners when signed in
  useEffect(() => {
    const db = getClientDb();
    if (!user || !db) return;

    const unsubEnroll = onSnapshot(
      collection(db, "users", user.uid, "enrollments"),
      (snap) => {
        setEnrollments(
          snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<EnrollmentRecord, "id">) }))
        );
      },
      () => {}
    );

    const unsubBookmarks = onSnapshot(
      collection(db, "users", user.uid, "bookmarks"),
      (snap) => {
        setBookmarks(
          snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<BookmarkRecord, "id">) }))
        );
      },
      () => {}
    );

    // Note: Firestore rules restrict list on orders to existing().userId == auth.uid,
    // so always query with where("userId", "==", user.uid)!
    import("firebase/firestore").then(({ query, where }) => {
      const qOrders = query(collection(db, "orders"), where("userId", "==", user.uid));
      const unsubOrders = onSnapshot(
        qOrders,
        (snap) => {
          const rows = snap.docs.map((d) => ({
            id: d.id,
            ...(d.data() as Omit<OrderRecord, "id">),
          }));
          rows.sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
          setOrders(rows);
        },
        () => {}
      );
      unsubOrdersRef = unsubOrders;
    });

    let unsubOrdersRef: (() => void) | null = null;

    return () => {
      unsubEnroll();
      unsubBookmarks();
      if (unsubOrdersRef) unsubOrdersRef();
    };
  }, [user]);

  const openAuthModal = useCallback((reason = "", onAfterLogin?: () => void) => {
    setAuthModalReason(reason);
    setAfterLoginCb(() => onAfterLogin || null);
    setAuthModalError(null);
    setAuthModalOpen(true);
  }, []);

  const closeAuthModal = useCallback(() => {
    setAuthModalOpen(false);
    setAuthModalReason("");
    setAuthModalError(null);
    setAfterLoginCb(null);
  }, []);

  const signInWithGoogle = useCallback(async (): Promise<boolean> => {
    const auth = getClientAuth();
    if (!auth) {
      toast("Firebase keys missing in .env.local.", "error");
      return false;
    }
    setAuthModalError(null);
    try {
      await signInWithPopup(auth, googleProvider);
      setAuthModalOpen(false);
      setAuthModalError(null);
      toast("Welcome to DevSam Academy!");
      if (afterLoginCb) {
        const cb = afterLoginCb;
        setAfterLoginCb(null);
        window.setTimeout(cb, 150);
      }
      return true;
    } catch (err) {
      const code =
        typeof err === "object" && err !== null && "code" in err
          ? String((err as { code?: unknown }).code || "")
          : "";
      if (code === "auth/unauthorized-domain") {
        const host = typeof window !== "undefined" ? window.location.hostname : "";
        setAuthModalError({
          code,
          hostname: host,
          message: `Sign-in is not yet enabled on ${host || "this domain"}. Please open gurukul-web-wheat.vercel.app or contact support.`,
        });
        toast("Sign-in domain is not authorized yet.", "error");
      } else if (code === "auth/popup-blocked") {
        const message = "Popup blocked by your browser. Please allow popups for this site and retry.";
        setAuthModalError({ code, message });
        toast(message, "error");
      } else if (code === "auth/popup-closed-by-user" || code === "auth/cancelled-popup-request") {
        toast("Sign-in popup closed. Tap Continue with Google to retry.", "info");
      } else if (code === "auth/network-request-failed") {
        const message = "Network error while connecting to Google Sign-In. Check your internet and try again.";
        setAuthModalError({ code, message });
        toast(message, "error");
      } else {
        const message = err instanceof Error ? err.message : "Google Sign-In failed.";
        setAuthModalError({ code, message });
        toast(message, "error");
      }
      return false;
    }
  }, [afterLoginCb, toast]);

  const logout = useCallback(async () => {
    const auth = getClientAuth();
    if (!auth) return;
    await signOut(auth);
    toast("Signed out cleanly.", "info");
  }, [toast]);

  const setGoal = useCallback(
    async (category: CategoryOption, label: string | null = null) => {
      const safeCat = normalizeCategory(category);
      const safeLabel = label ? label.trim().slice(0, 120) : null;
      setSelectedCategory(safeCat);
      setSelectedGoalLabel(safeLabel);
      try {
        localStorage.setItem(LS_GOAL_CAT, safeCat);
        if (safeLabel) localStorage.setItem(LS_GOAL_LABEL, safeLabel);
        else localStorage.removeItem(LS_GOAL_LABEL);
      } catch {
        // ignore
      }
      const db = getClientDb();
      if (user && db) {
        try {
          await setDoc(
            doc(db, "users", user.uid),
            {
              selectedCategory: safeCat,
              selectedGoalLabel: safeLabel,
              selectedGoalPath: safeLabel ? [safeLabel] : [],
              updatedAt: serverTimestamp(),
            },
            { merge: true }
          );
          setProfile((prev) =>
            prev
              ? {
                  ...prev,
                  selectedCategory: safeCat,
                  selectedGoalLabel: safeLabel,
                }
              : prev
          );
        } catch {
          // keep local state even if offline
        }
      }
      toast(safeLabel ? `Goal updated: ${safeLabel}` : `Showing ${safeCat} batches`);
    },
    [user, toast]
  );

  const setPreferredLanguage = useCallback(
    async (lang: "en" | "hi") => {
      setPreferredLanguageState(lang);
      try {
        localStorage.setItem(LS_LANG, lang);
      } catch {
        // ignore
      }
      const db = getClientDb();
      if (user && db) {
        try {
          await setDoc(
            doc(db, "users", user.uid),
            { preferredLanguage: lang, updatedAt: serverTimestamp() },
            { merge: true }
          );
          setProfile((prev) => (prev ? { ...prev, preferredLanguage: lang } : prev));
        } catch {
          // ignore
        }
      }
      toast(lang === "hi" ? "Language set to हिंदी" : "Language set to English");
    },
    [user, toast]
  );

  const isEnrolled = useCallback(
    (itemId: string) => enrollments.some((e) => e.itemId === itemId || e.id === itemId),
    [enrollments]
  );

  const getEnrollment = useCallback(
    (itemId: string) => enrollments.find((e) => e.itemId === itemId || e.id === itemId),
    [enrollments]
  );

  const isBookmarked = useCallback(
    (noteId: string) => bookmarks.some((b) => b.noteId === noteId || b.id === noteId),
    [bookmarks]
  );

  const toggleBookmark = useCallback(
    async (payload: {
      noteId: string;
      title: string;
      subject: string;
      itemType?: "NOTE" | "BATCH";
      subtitle?: string;
      bannerUrl?: string;
    }) => {
      if (!user) {
        openAuthModal("Sign in with Google to save bookmarks across your phone and web.");
        return;
      }
      const db = getClientDb();
      if (!db) return;
      const { deleteDoc } = await import("firebase/firestore");
      const ref = doc(db, "users", user.uid, "bookmarks", payload.noteId);
      const exists = bookmarks.some((b) => b.noteId === payload.noteId);
      try {
        if (exists) {
          await deleteDoc(ref);
          toast("Removed from bookmarks", "info");
        } else {
          await setDoc(ref, {
            noteId: payload.noteId,
            title: payload.title.slice(0, 160),
            subject: (payload.subject || "General").slice(0, 80),
            itemType: payload.itemType || "NOTE",
            subtitle: payload.subtitle ? payload.subtitle.slice(0, 160) : null,
            bannerUrl: payload.bannerUrl ? payload.bannerUrl.slice(0, 500) : null,
            createdAt: serverTimestamp(),
          });
          toast("Saved to bookmarks!");
        }
      } catch (err) {
        toast(err instanceof Error ? err.message : "Could not update bookmark", "error");
      }
    },
    [user, bookmarks, openAuthModal, toast]
  );

  return (
    <AppContext.Provider
      value={{
        user,
        profile,
        authLoading,
        isConfigured: isFirebaseConfigured,
        enrollments,
        bookmarks,
        orders,
        goalCatalog,
        selectedCategory,
        selectedGoalLabel,
        preferredLanguage,
        isDark,
        toggleTheme,
        setGoal,
        setPreferredLanguage,
        openAuthModal,
        closeAuthModal,
        authModalOpen,
        authModalReason,
        authModalError,
        goalModalOpen,
        setGoalModalOpen,
        signInWithGoogle,
        logout,
        isEnrolled,
        getEnrollment,
        isBookmarked,
        toggleBookmark,
        toasts,
        toast,
        dismissToast,
      }}
    >
      {children}
    </AppContext.Provider>
  );
};

export function useApp() {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error("useApp must be used inside AppProvider");
  return ctx;
}
