/**
 * White-label authentication credentials & endpoints for DevSam Academy.
 * Supply real production keys via Expo env vars (`EXPO_PUBLIC_*`).
 */
export const authConfig = {
  instituteName: 'DevSam Academy',
  truecallerClientId: process.env.EXPO_PUBLIC_TRUECALLER_CLIENT_ID ?? '',
  truecallerVerifyApiUrl: process.env.EXPO_PUBLIC_TRUECALLER_VERIFY_API_URL ?? '',
  playStorePackageId: 'com.truecaller',
  playStoreMarketUri: 'market://details?id=com.truecaller',
  playStoreWebUrl: 'https://play.google.com/store/apps/details?id=com.truecaller',
  googleWebClientId: process.env.EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID ?? '',
  termsUrl: 'https://devsamacademy.in/terms',
  privacyUrl: 'https://devsamacademy.in/privacy',
} as const;

export function isTruecallerConfigured(): boolean {
  return (
    authConfig.truecallerClientId.length > 0 &&
    authConfig.truecallerVerifyApiUrl.startsWith('https://')
  );
}
