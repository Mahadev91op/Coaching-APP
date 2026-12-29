import Constants from 'expo-constants';
import { Linking, NativeModules, Platform } from 'react-native';
import { authConfig } from '../config/authConfig';

export interface TruecallerAuthResult {
  authorizationCode: string;
  state: string;
}

interface NativePhoneHintModule {
  requestPhoneNumberHint: () => Promise<string | null>;
  isPackageInstalled: (packageName: string) => Promise<boolean>;
  requestTruecallerOAuth: (params: {
    clientId: string;
    codeChallenge: string;
    state: string;
  }) => Promise<TruecallerAuthResult>;
}

const nativeModule = NativeModules.DevSamPhoneBridge as NativePhoneHintModule | undefined;

export function isRunningInExpoGo(): boolean {
  return Constants.appOwnership === 'expo';
}

export function normalizeIndianPhone(raw: string | null | undefined): string | null {
  if (!raw) return null;
  const digits = raw.replace(/\D/g, '');
  const normalized =
    digits.length === 12 && digits.startsWith('91')
      ? digits.slice(2)
      : digits.length === 11 && digits.startsWith('0')
        ? digits.slice(1)
        : digits;

  if (normalized.length === 10 && /^[6-9]/.test(normalized)) {
    return normalized;
  }
  return null;
}

/**
 * Calls Google Play Services Phone Number Hint API on Android dev/production builds.
 * Returns null safely in Expo Go or when user dismisses the SIM sheet (no crash, no fake number).
 */
export async function requestAndroidPhoneNumberHint(): Promise<string | null> {
  if (Platform.OS !== 'android') return null;
  if (!nativeModule?.requestPhoneNumberHint) {
    return null;
  }
  try {
    const raw = await nativeModule.requestPhoneNumberHint();
    return normalizeIndianPhone(raw);
  } catch {
    return null;
  }
}

/**
 * Checks whether `com.truecaller` is installed on Android.
 * Falls back to `Linking.canOpenURL` when native package bridge is unavailable.
 */
export async function checkTruecallerInstalled(): Promise<boolean> {
  if (Platform.OS !== 'android') return false;
  try {
    if (nativeModule?.isPackageInstalled) {
      return await nativeModule.isPackageInstalled(authConfig.playStorePackageId);
    }
    return await Linking.canOpenURL('truecallersdk://truesdk/web_verify');
  } catch {
    return false;
  }
}

/**
 * Triggers native Truecaller OAuth v3 PKCE flow.
 * Throws a clear error if running inside Expo Go or if native SDK isn't linked yet.
 */
export async function startNativeTruecallerOAuth(params: {
  clientId: string;
  codeChallenge: string;
  state: string;
}): Promise<TruecallerAuthResult> {
  if (!nativeModule?.requestTruecallerOAuth) {
    throw new Error(
      isRunningInExpoGo()
        ? 'Truecaller native SDK requires a Dev Build / APK. Use Google / Gmail 1-Tap or SMS OTP in Expo Go.'
        : 'Truecaller native bridge is not linked in this build.'
    );
  }
  return nativeModule.requestTruecallerOAuth(params);
}

export async function openTruecallerPlayStore(): Promise<void> {
  try {
    const canOpenMarket = await Linking.canOpenURL(authConfig.playStoreMarketUri);
    await Linking.openURL(
      canOpenMarket ? authConfig.playStoreMarketUri : authConfig.playStoreWebUrl
    );
  } catch {
    await Linking.openURL(authConfig.playStoreWebUrl);
  }
}
