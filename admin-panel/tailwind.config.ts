import type { Config } from "tailwindcss";

const config: Config = {
  darkMode: "class",
  content: ["./src/**/*.{js,ts,jsx,tsx,mdx}"],
  theme: {
    extend: {
      colors: {
        canvas: "rgb(var(--astryx-canvas) / <alpha-value>)",
        well: "rgb(var(--astryx-well) / <alpha-value>)",
        card: "rgb(var(--astryx-card) / <alpha-value>)",
        border: "rgb(var(--astryx-border) / <alpha-value>)",
        "border-strong": "rgb(var(--astryx-border-strong) / <alpha-value>)",
        ink: "rgb(var(--astryx-ink) / <alpha-value>)",
        slate: "rgb(var(--astryx-slate) / <alpha-value>)",
        muted: "rgb(var(--astryx-muted) / <alpha-value>)",
        brand: "rgb(var(--astryx-brand) / <alpha-value>)",
        "brand-soft": "rgb(var(--astryx-brand-soft) / <alpha-value>)",
        violet: "rgb(var(--astryx-violet) / <alpha-value>)",
        "violet-soft": "rgb(var(--astryx-violet-soft) / <alpha-value>)",
        success: "rgb(var(--astryx-success) / <alpha-value>)",
        "success-soft": "rgb(var(--astryx-success-soft) / <alpha-value>)",
        teal: "rgb(var(--astryx-teal) / <alpha-value>)",
        "teal-soft": "rgb(var(--astryx-teal-soft) / <alpha-value>)",
        warning: "rgb(var(--astryx-warning) / <alpha-value>)",
        "warning-soft": "rgb(var(--astryx-warning-soft) / <alpha-value>)",
        danger: "rgb(var(--astryx-danger) / <alpha-value>)",
        "danger-soft": "rgb(var(--astryx-danger-soft) / <alpha-value>)",
        whatsapp: "rgb(var(--astryx-whatsapp) / <alpha-value>)",
      },
      fontFamily: {
        sans: ["var(--font-inter)", "system-ui", "sans-serif"],
        display: ["var(--font-jakarta)", "var(--font-inter)", "system-ui", "sans-serif"],
      },
      borderRadius: {
        panel: "18px",
        card: "16px",
        input: "12px",
      },
    },
  },
  plugins: [],
};

export default config;
