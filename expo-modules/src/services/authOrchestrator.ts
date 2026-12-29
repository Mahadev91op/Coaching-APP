import { featuresConfig } from '../config/featuresConfig';
import { isTruecallerInstalled } from './truecallerService';

export type AuthSheetDecision =
  | { type: 'OPEN_TRUECALLER_SHEET' }
  | { type: 'OPEN_UNAVAILABLE_GMAIL_SHEET' }
  | { type: 'MANUAL_ENTRY' };

/**
 * Coordinates Truecaller availability check vs graceful 1-tap Google/Gmail fallback.
 */
export async function resolvePostHintAuthAction(): Promise<AuthSheetDecision> {
  const installed = await isTruecallerInstalled();
  if (installed) {
    return { type: 'OPEN_TRUECALLER_SHEET' };
  }
  if (featuresConfig.allowTruecallerFallbackToGmail && featuresConfig.enableGoogleGmailAuth) {
    return { type: 'OPEN_UNAVAILABLE_GMAIL_SHEET' };
  }
  return { type: 'MANUAL_ENTRY' };
}
