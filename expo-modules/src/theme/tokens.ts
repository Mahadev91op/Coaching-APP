/**
 * Centralized DevSam Academy theme tokens for Expo Router modules.
 * Meta Astryx-inspired Warm Sand (PW-style) palette synced identically with Android Color.kt.
 * Screens reference these semantic tokens exclusively (zero inline hex strings).
 */
export const colors = {
  primary: '#4F46E5',
  primaryPressed: '#3730A3',
  primarySoft: '#EFEDFD',
  violet: '#7C3AED',
  violetSoft: '#F4EEFE',
  whatsapp: '#25D366',
  // Subtle warm off-white canvas, soft light stone wells, crisp white cards
  background: '#FAF8F4',
  surface: '#F4F2ED',
  cardSurface: '#FFFFFF',
  border: '#EAE7E0',
  borderStrong: '#D9D4C9',
  // 3-tier warm espresso ink hierarchy
  ink: '#1A1815',
  slate: '#453E35',
  muted: '#6E655A',
  // Semantic accents
  success: '#16A34A',
  successSoft: '#EAF8EF',
  warning: '#B45309',
  warningSoft: '#FDF5E3',
  danger: '#BE123C',
  dangerSoft: '#FCECEF',
  // Harmonized crisp pastels tuned for subtle warm off-white
  tealSoft: '#E6F5F2',
  teal: '#115E59',
  lavenderSoft: '#F2EEFC',
  lavender: '#5B21B6',
  amberSoft: '#FDF4E1',
  amber: '#92400E',
  butterSoft: '#FCF6D6',
  butter: '#854D0E',
  creamSoft: '#FCF1E4',
  cream: '#9A3412',
  lemonSoft: '#FCF7DC',
  lemon: '#92400E',
  skySoft: '#ECF4FA',
  sky: '#075985',
  roseSoft: '#FCEBED',
  rose: '#9F1239',
  mintSoft: '#E8F7EC',
  mint: '#166534',
  onPrimary: '#FFFFFF',
} as const;

export const typography = {
  displayWeight: '800' as const,
  headingWeight: '700' as const,
  bodyWeight: '500' as const,
  metaWeight: '600' as const,
};

export const spacing = {
  xs: 4,
  sm: 8,
  md: 12,
  lg: 16,
  xl: 24,
} as const;

export const radii = {
  sm: 10,
  md: 14,
  lg: 18,
  xl: 24,
  pill: 999,
} as const;
