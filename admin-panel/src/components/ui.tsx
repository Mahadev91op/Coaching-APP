"use client";

import React from "react";
import { X, AlertTriangle, CheckCircle2, Info, Loader2 } from "lucide-react";
import type { ToastMessage } from "../lib/auth";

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
  variant = "dark",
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
    md: "h-10 px-4 text-sm rounded-input gap-2",
    lg: "h-11 px-5 text-sm rounded-input gap-2",
  };
  return (
    <button
      disabled={disabled || loading}
      className={`inline-flex items-center justify-center font-bold whitespace-nowrap disabled:opacity-50 disabled:cursor-not-allowed ${variants[variant]} ${sizes[size]} ${className}`}
      {...props}
    >
      {loading && <Loader2 className="w-4 h-4 animate-spin" />}
      {children}
    </button>
  );
};

export const Field: React.FC<{
  label: string;
  hint?: string;
  required?: boolean;
  className?: string;
  children: React.ReactNode;
}> = ({ label, hint, required, className = "", children }) => (
  <label className={`flex flex-col gap-1.5 ${className}`}>
    <span className="text-xs font-bold text-slate tracking-wide">
      {label}
      {required && <span className="text-danger ml-0.5">*</span>}
    </span>
    {children}
    {hint && <span className="text-[11px] font-medium text-muted">{hint}</span>}
  </label>
);

const inputBase =
  "w-full rounded-input border border-border-strong bg-card px-3 text-sm text-ink placeholder:text-muted focus:outline-none focus:ring-2 focus:ring-brand/30 focus:border-brand transition";

export const Input: React.FC<React.InputHTMLAttributes<HTMLInputElement>> = ({
  className = "",
  ...props
}) => <input className={`h-10 ${inputBase} ${className}`} {...props} />;

export const Textarea: React.FC<React.TextareaHTMLAttributes<HTMLTextAreaElement>> = ({
  className = "",
  ...props
}) => <textarea className={`py-2.5 min-h-[84px] ${inputBase} ${className}`} {...props} />;

export const Select: React.FC<React.SelectHTMLAttributes<HTMLSelectElement>> = ({
  className = "",
  children,
  ...props
}) => (
  <select className={`h-10 ${inputBase} ${className}`} {...props}>
    {children}
  </select>
);

export const Switch: React.FC<{
  checked: boolean;
  onChange: (checked: boolean) => void;
  label?: string;
  description?: string;
}> = ({ checked, onChange, label, description }) => (
  <button
    type="button"
    role="switch"
    aria-checked={checked}
    onClick={() => onChange(!checked)}
    className="flex items-center gap-3 text-left group"
  >
    <span
      className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full border transition-colors ${
        checked ? "bg-success border-success" : "bg-well border-border-strong"
      }`}
    >
      <span
        className={`inline-block h-4 w-4 rounded-full bg-white shadow-sm transition-transform ${
          checked ? "translate-x-6" : "translate-x-1"
        }`}
      />
    </span>
    {(label || description) && (
      <span className="flex flex-col">
        {label && <span className="text-sm font-bold text-ink">{label}</span>}
        {description && <span className="text-xs text-muted">{description}</span>}
      </span>
    )}
  </button>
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
      className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-extrabold uppercase tracking-wide whitespace-nowrap ${tones[tone]} ${className}`}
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
  <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5">
    <div>
      <h1 className="text-2xl font-extrabold tracking-tight text-ink">{title}</h1>
      {subtitle && <p className="text-sm text-muted mt-0.5">{subtitle}</p>}
    </div>
    {action && <div className="flex flex-wrap items-center gap-2">{action}</div>}
  </div>
);

export const StatCard: React.FC<{
  label: string;
  value: string | number;
  helper?: string;
  icon: React.ReactNode;
  tone?: BadgeTone;
  onClick?: () => void;
}> = ({ label, value, helper, icon, tone = "brand", onClick }) => {
  const iconTone: Record<BadgeTone, string> = {
    neutral: "bg-well text-ink",
    brand: "bg-brand-soft text-brand",
    success: "bg-success-soft text-success",
    warning: "bg-warning-soft text-warning",
    danger: "bg-danger-soft text-danger",
  };
  return (
    <Card
      onClick={onClick}
      className={`flex items-start justify-between gap-3 ${
        onClick ? "cursor-pointer hover:border-brand/50" : ""
      }`}
    >
      <div className="min-w-0">
        <p className="text-xs font-bold uppercase tracking-wider text-muted">{label}</p>
        <p className="text-3xl font-extrabold text-ink mt-1.5 tabular-nums">{value}</p>
        {helper && <p className="text-xs font-medium text-muted mt-1 truncate">{helper}</p>}
      </div>
      <div className={`w-11 h-11 rounded-input flex items-center justify-center shrink-0 ${iconTone[tone]}`}>
        {icon}
      </div>
    </Card>
  );
};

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

export const SkeletonRows: React.FC<{ count?: number }> = ({ count = 4 }) => (
  <div className="space-y-3">
    {Array.from({ length: count }).map((_, i) => (
      <div
        key={i}
        className="h-16 rounded-card border border-border bg-card animate-pulse"
      />
    ))}
  </div>
);

export const Drawer: React.FC<{
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  width?: "md" | "lg" | "xl";
  footer?: React.ReactNode;
  children: React.ReactNode;
}> = ({ open, onClose, title, subtitle, width = "lg", footer, children }) => {
  if (!open) return null;
  const widths = {
    md: "max-w-lg",
    lg: "max-w-2xl",
    xl: "max-w-4xl",
  };
  return (
    <div className="fixed inset-0 z-50 flex justify-end">
      <div className="fixed inset-0 bg-ink/40 backdrop-blur-[2px]" onClick={onClose} />
      <div
        className={`relative z-10 w-full ${widths[width]} h-full bg-card border-l border-border-strong flex flex-col animate-drawer-in`}
      >
        <div className="flex items-center justify-between px-6 py-4 border-b border-border shrink-0">
          <div className="min-w-0 pr-4">
            <h2 className="text-lg font-extrabold text-ink truncate">{title}</h2>
            {subtitle && <p className="text-xs text-muted truncate mt-0.5">{subtitle}</p>}
          </div>
          <button
            onClick={onClose}
            aria-label="Close panel"
            className="w-10 h-10 rounded-input border border-border-strong flex items-center justify-center text-slate hover:bg-well"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="flex-1 overflow-y-auto p-6 space-y-5">{children}</div>
        {footer && (
          <div className="px-6 py-4 border-t border-border bg-canvas flex items-center justify-end gap-2.5 shrink-0">
            {footer}
          </div>
        )}
      </div>
    </div>
  );
};

export const ConfirmDialog: React.FC<{
  open: boolean;
  title: string;
  description: string;
  confirmLabel?: string;
  tone?: "danger" | "success" | "dark";
  loading?: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}> = ({
  open,
  title,
  description,
  confirmLabel = "Confirm",
  tone = "danger",
  loading = false,
  onCancel,
  onConfirm,
}) => {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center p-4">
      <div className="fixed inset-0 bg-ink/45 backdrop-blur-[2px]" onClick={onCancel} />
      <Card className="relative z-10 w-full max-w-md animate-fade-up">
        <div className="flex items-start gap-3">
          <div
            className={`w-10 h-10 rounded-input flex items-center justify-center shrink-0 ${
              tone === "danger"
                ? "bg-danger-soft text-danger"
                : tone === "success"
                ? "bg-success-soft text-success"
                : "bg-well text-ink"
            }`}
          >
            <AlertTriangle className="w-5 h-5" />
          </div>
          <div className="min-w-0">
            <h3 className="text-base font-extrabold text-ink">{title}</h3>
            <p className="text-sm text-slate mt-1">{description}</p>
          </div>
        </div>
        <div className="flex items-center justify-end gap-2 mt-6">
          <Button variant="secondary" onClick={onCancel} disabled={loading}>
            Cancel
          </Button>
          <Button variant={tone} onClick={onConfirm} loading={loading}>
            {confirmLabel}
          </Button>
        </div>
      </Card>
    </div>
  );
};

export const ToastViewport: React.FC<{
  toasts: ToastMessage[];
  onDismiss: (id: string) => void;
}> = ({ toasts, onDismiss }) => {
  if (!toasts.length) return null;
  return (
    <div className="fixed bottom-5 right-5 z-[70] flex flex-col gap-2 max-w-sm w-full pointer-events-none">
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
