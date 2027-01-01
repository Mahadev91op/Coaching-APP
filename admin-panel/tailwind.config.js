/** @type {import('tailwindcss').Config} */
export default {
  darkMode: "class",
  content: ["./index.html", "./src/**/*.{js,ts,jsx,tsx}"],
  theme: {
    extend: {
      fontFamily: {
        sans: ['"Plus Jakarta Sans"', '"Inter"', "system-ui", "sans-serif"],
      },
      colors: {
        canvas: "var(--astryx-bg)",
        well: "var(--astryx-well)",
        card: "var(--astryx-card)",
        border: "var(--astryx-border)",
        "border-strong": "var(--astryx-border-strong)",
        ink: "var(--astryx-ink)",
        slate: "var(--astryx-slate)",
        muted: "var(--astryx-muted)",
        brand: {
          DEFAULT: "var(--astryx-primary)",
          soft: "var(--astryx-primary-soft)",
          ink: "var(--astryx-primary-ink)",
        },
        success: {
          DEFAULT: "var(--astryx-success)",
          soft: "var(--astryx-success-soft)",
        },
        warning: {
          DEFAULT: "var(--astryx-warning)",
          soft: "var(--astryx-warning-soft)",
        },
        danger: {
          DEFAULT: "var(--astryx-danger)",
          soft: "var(--astryx-danger-soft)",
        },
      },
      borderRadius: {
        card: "16px",
        panel: "18px",
        input: "12px",
      },
    },
  },
  plugins: [],
};
