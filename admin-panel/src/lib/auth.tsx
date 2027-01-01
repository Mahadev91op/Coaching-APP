"use client";

import React, { createContext, useContext, useEffect, useState, useCallback } from "react";
import { onAuthStateChanged, signInWithPopup, signOut, type User } from "firebase/auth";
import { doc, getDoc } from "firebase/firestore";
import { auth, db, googleProvider, isFirebaseConfigured, SUPER_ADMIN_EMAIL } from "./firebase";

export type AuthStatus = "loading" | "unconfigured" | "signed_out" | "unauthorized" | "authorized";

export interface ToastMessage {
  id: string;
  kind: "success" | "error" | "info";
  text: string;
}

interface AdminContextValue {
  user: User | null;
  status: AuthStatus;
  role: "SUPER_ADMIN" | "EDITOR" | null;
  authError: string;
  authErrorCode: string;
  blockedHostname: string;
  isDark: boolean;
  toggleTheme: () => void;
  loginWithGoogle: () => Promise<void>;
  logout: () => Promise<void>;
  toasts: ToastMessage[];
  toast: (text: string, kind?: ToastMessage["kind"]) => void;
  dismissToast: (id: string) => void;
}

const AdminContext = createContext<AdminContextValue | null>(null);

export const AdminProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [status, setStatus] = useState<AuthStatus>(isFirebaseConfigured ? "loading" : "unconfigured");
  const [role, setRole] = useState<"SUPER_ADMIN" | "EDITOR" | null>(null);
  const [authError, setAuthError] = useState("");
  const [authErrorCode, setAuthErrorCode] = useState("");
  const [blockedHostname, setBlockedHostname] = useState("");
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const [isDark, setIsDark] = useState<boolean>(() => {
    if (typeof window === "undefined") return false;
    try {
      return window.localStorage.getItem("devsam_admin_theme") === "dark";
    } catch {
      return false;
    }
  });

  useEffect(() => {
    const root = document.documentElement;
    if (isDark) root.classList.add("dark");
    else root.classList.remove("dark");
    try {
      localStorage.setItem("devsam_admin_theme", isDark ? "dark" : "light");
    } catch {
      // ignore storage errors
    }
  }, [isDark]);

  const toggleTheme = useCallback(() => setIsDark((prev) => !prev), []);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const toast = useCallback(
    (text: string, kind: ToastMessage["kind"] = "success") => {
      const id = `${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
      setToasts((prev) => [...prev.slice(-3), { id, kind, text }]);
      window.setTimeout(() => dismissToast(id), 3600);
    },
    [dismissToast]
  );

  useEffect(() => {
    if (!isFirebaseConfigured || !auth || !db) {
      setStatus("unconfigured");
      return;
    }
    const firestore = db;
    const unsub = onAuthStateChanged(auth, async (current) => {
      setAuthError("");
      setAuthErrorCode("");
      setBlockedHostname("");
      if (!current) {
        setUser(null);
        setRole(null);
        setStatus("signed_out");
        return;
      }
      setUser(current);
      const email = (current.email || "").toLowerCase().trim();
      if (!email || !current.emailVerified) {
        setRole(null);
        setAuthError("Your Google email must be verified to access DevSam Academy Admin.");
        setStatus("unauthorized");
        return;
      }
      if (email === SUPER_ADMIN_EMAIL) {
        setRole("SUPER_ADMIN");
        setStatus("authorized");
        return;
      }
      try {
        const snap = await getDoc(doc(firestore, "admins", email));
        if (snap.exists() && snap.data()?.isActive === true) {
          setRole(snap.data()?.role === "SUPER_ADMIN" ? "SUPER_ADMIN" : "EDITOR");
          setStatus("authorized");
        } else {
          setRole(null);
          setStatus("unauthorized");
        }
      } catch (err) {
        setRole(null);
        setAuthError(err instanceof Error ? err.message : "Could not verify admin permissions.");
        setStatus("unauthorized");
      }
    });
    return () => unsub();
  }, []);

  const loginWithGoogle = useCallback(async () => {
    if (!auth) return;
    setAuthError("");
    setAuthErrorCode("");
    setBlockedHostname("");
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err) {
      const code =
        typeof err === "object" && err !== null && "code" in err
          ? String((err as { code?: unknown }).code || "")
          : "";
      setAuthErrorCode(code);
      if (code === "auth/unauthorized-domain") {
        const host = typeof window !== "undefined" ? window.location.hostname : "";
        setBlockedHostname(host);
        setAuthError(
          `This domain (${host || "current host"}) is not yet allowed in Firebase Authentication.`
        );
      } else if (code === "auth/popup-blocked") {
        setAuthError("Sign-in popup was blocked by your browser. Please allow popups for this site and try again.");
      } else if (code === "auth/popup-closed-by-user" || code === "auth/cancelled-popup-request") {
        setAuthError("Sign-in popup was closed before completing login.");
      } else if (code === "auth/network-request-failed") {
        setAuthError("Network error during Google Sign-In. Check your internet connection and retry.");
      } else {
        setAuthError(err instanceof Error ? err.message : "Google Sign-In cancelled or failed.");
      }
    }
  }, []);

  const logout = useCallback(async () => {
    if (!auth) return;
    await signOut(auth);
  }, []);

  return (
    <AdminContext.Provider
      value={{
        user,
        status,
        role,
        authError,
        authErrorCode,
        blockedHostname,
        isDark,
        toggleTheme,
        loginWithGoogle,
        logout,
        toasts,
        toast,
        dismissToast,
      }}
    >
      {children}
    </AdminContext.Provider>
  );
};

export function useAdmin() {
  const ctx = useContext(AdminContext);
  if (!ctx) throw new Error("useAdmin must be used inside AdminProvider");
  return ctx;
}
