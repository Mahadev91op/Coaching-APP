"use client";

import React from "react";
import { AlertTriangle, CheckCircle2, Info, Loader2, X } from "lucide-react";
import type { ToastMessage } from "@/lib/store";

export const Card: React.FC<
  React.HTMLAttributes<HTMLDivElement> & { padded?: boolean }
> = ({ className = "", padded = true, children, ...props }) => (
  <div
    className={`rounded-panel border border-border-strong bg-card ${padded ? "p-5" : ""} ${className}`}
    {...props}
  >
    {children}
  </div>
);

type ButtonVariant = "primary" | "dark" | "secondary" | "success" | "danger" | "ghost";

export const Button: React.FC<
  React.ButtonHTMLAttributes<HTMLButtonElement> & {
    variant?: ButtonVariant;
    size?: "sm" | "md" | "lg";
    loading?: boolean;
  }
> = ({
  variant = "primary",
  size = "md",
  loading = false,
  disabled,
  className = "",
  children,
  ...props
}) => {
  const variants: Record<ButtonVariant, string> = {
    primary: "bg-brand text-white hover:opacity-90 border border-transparent",
    dark: "bg-ink text-card hover:opacity-90 border border-transparent",
    secondary: "bg-card text-ink border border-border-strong hover:bg-well",
    success: "bg-success text-white hover:opacity-90 border border-transparent",
    danger: "bg-danger-soft text-danger border border-danger/30 hover:bg-danger hover:text-white",
    ghost: "bg-transparent text-slate hover:bg-well hover:text-ink border border-transparent",
  };
  const sizes = {
    sm: "h-9 px-3 text-xs rounded-lg gap-1.5",
    md: "h-11 px-4 text-sm rounded-input gap-2",
    lg: "h-12 px-5 text-sm rounded-input gap-2",
  };
  return (
    <button
      disabled={disabled || loading}
      className={`press-scale inline-flex items-center justify-center font-bold whitespace-nowrap disabled:opacity-50 disabled:cursor-not-allowed ${variants[variant]} ${sizes[size]} ${className}`}
      {...props}
    >
      {loading && <Loader2 className="w-4 h-4 animate-spin" />}
      {children}
    </button>
  );
};

export const Input: React.FC<React.InputHTMLAttributes<HTMLInputElement>> = ({
  className = "",
  ...props
}) => (
  <input
    className={`h-11 w-full rounded-input border border-border-strong bg-card px-3.5 text-sm text-ink placeholder:text-muted focus:outline-none focus:ring-2 focus:ring-brand/30 focus:border-brand transition ${className}`}
    {...props}
  />
);

export const Field: React.FC<{
  label: string;
  hint?: string;
  required?: boolean;
  children: React.ReactNode;
}> = ({ label, hint, required, children }) => (
  <div className="space-y-1.5">
    <div className="flex items-center justify-between gap-2">
      <label className="text-xs font-extrabold uppercase tracking-wider text-slate">
        {label}
        {required && <span className="text-danger ml-0.5">*</span>}
      </label>
      {hint && <span className="text-[11px] font-medium text-muted">{hint}</span>}
    </div>
    {children}
  </div>
);

type BadgeTone = "neutral" | "brand" | "success" | "warning" | "danger";

export const Badge: React.FC<{
  tone?: BadgeTone;
  className?: string;
  children: React.ReactNode;
}> = ({ tone = "neutral", className = "", children }) => {
  const tones: Record<BadgeTone, string> = {
    neutral: "bg-well text-slate border border-border",
    brand: "bg-brand-soft text-brand border border-brand/20",
    success: "bg-success-soft text-success border border-success/25",
    warning: "bg-warning-soft text-warning border border-warning/25",
    danger: "bg-danger-soft text-danger border border-danger/25",
  };
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-extrabold tracking-wide whitespace-nowrap ${tones[tone]} ${className}`}
    >
      {children}
    </span>
  );
};

export const SectionHeader: React.FC<{
  title: string;
  subtitle?: string;
  action?: React.ReactNode;
}> = ({ title, subtitle, action }) => (
  <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-2.5 mb-4">
    <div>
      <h2 className="text-xl sm:text-2xl font-extrabold tracking-tight text-ink">{title}</h2>
      {subtitle && <p className="text-sm text-muted mt-0.5">{subtitle}</p>}
    </div>
    {action && <div className="flex items-center gap-2 shrink-0">{action}</div>}
  </div>
);

export const EmptyState: React.FC<{
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}> = ({ icon, title, description, action }) => (
  <Card className="flex flex-col items-center justify-center text-center py-12 px-6 border-dashed">
    <div className="w-12 h-12 rounded-2xl bg-well text-muted flex items-center justify-center mb-3">
      {icon}
    </div>
    <h3 className="text-base font-extrabold text-ink">{title}</h3>
    <p className="text-sm text-muted max-w-md mt-1">{description}</p>
    {action && <div className="mt-4">{action}</div>}
  </Card>
);

export const SkeletonGrid: React.FC<{ count?: number }> = ({ count = 6 }) => (
  <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
    {Array.from({ length: count }).map((_, i) => (
      <div key={i} className="rounded-panel border border-border bg-card overflow-hidden animate-pulse">
        <div className="h-40 bg-well" />
        <div className="p-4 space-y-2.5">
          <div className="h-4 w-24 rounded bg-well" />
          <div className="h-5 w-3/4 rounded bg-well" />
          <div className="h-4 w-1/2 rounded bg-well" />
        </div>
      </div>
    ))}
  </div>
);

export const Modal: React.FC<{
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  maxWidth?: string;
  children: React.ReactNode;
}> = ({ open, onClose, title, subtitle, maxWidth = "max-w-md", children }) => {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="fixed inset-0 bg-ink/45 backdrop-blur-[2px]" onClick={onClose} />
      <div
        className={`relative z-10 w-full ${maxWidth} rounded-panel border border-border-strong bg-card p-6 animate-fade-up max-h-[90vh] overflow-y-auto`}
      >
        <div className="flex items-start justify-between gap-3 mb-4">
          <div className="min-w-0">
            <h3 className="text-lg font-extrabold text-ink">{title}</h3>
            {subtitle && <p className="text-xs text-muted mt-0.5">{subtitle}</p>}
          </div>
          <button
            onClick={onClose}
            aria-label="Close modal"
            className="w-10 h-10 rounded-input border border-border-strong flex items-center justify-center text-slate hover:bg-well shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
};

export const ToastViewport: React.FC<{
  toasts: ToastMessage[];
  onDismiss: (id: string) => void;
}> = ({ toasts, onDismiss }) => {
  if (!toasts.length) return null;
  return (
    <div className="fixed bottom-20 lg:bottom-5 right-4 z-[70] flex flex-col gap-2 max-w-sm w-[calc(100vw-2rem)] pointer-events-none">
      {toasts.map((t) => (
        <div
          key={t.id}
          onClick={() => onDismiss(t.id)}
          className={`pointer-events-auto cursor-pointer flex items-center gap-2.5 rounded-input border px-4 py-3 text-sm font-bold shadow-sm animate-fade-up ${
            t.kind === "success"
              ? "bg-card border-success/40 text-ink"
              : t.kind === "error"
              ? "bg-card border-danger/40 text-danger"
              : "bg-card border-border-strong text-ink"
          }`}
        >
          {t.kind === "success" && <CheckCircle2 className="w-4 h-4 text-success shrink-0" />}
          {t.kind === "error" && <AlertTriangle className="w-4 h-4 text-danger shrink-0" />}
          {t.kind === "info" && <Info className="w-4 h-4 text-brand shrink-0" />}
          <span className="flex-1">{t.text}</span>
        </div>
      ))}
    </div>
  );
};
