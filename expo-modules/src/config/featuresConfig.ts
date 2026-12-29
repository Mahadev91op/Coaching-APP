/**
 * White-label feature flags for DevSam Academy.
 * Toggle auth methods per client deployment without editing UI components.
 */
export interface FeaturesConfig {
  enableGoogleGmailAuth: boolean;
  allowTruecallerFallbackToGmail: boolean;
  requireTruecallerAuth: boolean;
  requirePhoneAfterGoogle: boolean;
  enableSmsOtpFallback: boolean;
  enableQuickStrip: boolean;
  showNotesStore: boolean;
  showTestSeries: boolean;
  showFreeClasses: boolean;
  upiPaymentEnabled: boolean;
  upiQrTimerSeconds: number;
  enableDemoEnroll: boolean;
}

export const featuresConfig: FeaturesConfig = {
  enableGoogleGmailAuth: true,
  allowTruecallerFallbackToGmail: true,
  requireTruecallerAuth: false,
  requirePhoneAfterGoogle: false,
  enableSmsOtpFallback: true,
  enableQuickStrip: true,
  showNotesStore: true,
  showTestSeries: true,
  showFreeClasses: true,
  upiPaymentEnabled: true,
  upiQrTimerSeconds: 600,
  enableDemoEnroll: true,
};
