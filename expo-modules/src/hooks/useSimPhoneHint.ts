import { useEffect, useRef, useState } from 'react';
import { Platform } from 'react-native';
import { requestAndroidPhoneNumberHint } from '../services/nativePhoneBridge';

interface UseSimPhoneHintOptions {
  enabled?: boolean;
  onDetected: (tenDigitNumber: string) => void;
}

/**
 * Automatically invokes Android's zero-permission Phone Number Hint sheet once on Login mount.
 * Never requests dangerous READ_PHONE_STATE permissions and never populates fake numbers.
 */
export function useSimPhoneHint({ enabled = true, onDetected }: UseSimPhoneHintOptions) {
  const [isDetecting, setIsDetecting] = useState(false);
  const hasRunRef = useRef(false);

  useEffect(() => {
    if (!enabled || Platform.OS !== 'android' || hasRunRef.current) return;
    hasRunRef.current = true;

    let cancelled = false;
    setIsDetecting(true);

    requestAndroidPhoneNumberHint()
      .then((digits) => {
        if (!cancelled && digits) {
          onDetected(digits);
        }
      })
      .finally(() => {
        if (!cancelled) {
          setIsDetecting(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [enabled, onDetected]);

  return { isDetecting };
}
