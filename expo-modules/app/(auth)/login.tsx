import React, { useCallback, useState } from 'react';
import {
  ActivityIndicator,
  Linking,
  Pressable,
  SafeAreaView,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { router } from 'expo-router';
import { ShieldAlert } from 'lucide-react-native';
import { useTheme } from '../../src/context/ThemeContext';
import { authConfig } from '../../src/config/authConfig';
import { featuresConfig } from '../../src/config/featuresConfig';
import { ScallopedHeroBadge } from '../../src/components/auth/ScallopedHeroBadge';
import { TruecallerLoginSheet } from '../../src/components/auth/TruecallerLoginSheet';
import { TruecallerUnavailableSheet } from '../../src/components/auth/TruecallerUnavailableSheet';
import { useSimPhoneHint } from '../../src/hooks/useSimPhoneHint';
import { resolvePostHintAuthAction } from '../../src/services/authOrchestrator';
import {
  openInstallTruecaller,
  verifyWithTruecaller,
} from '../../src/services/truecallerService';
import { signInWithGoogleGmail } from '../../src/services/googleAuthService';

export default function LoginScreen() {
  const { colors } = useTheme();
  const [phoneDigits, setPhoneDigits] = useState('');
  const [language, setLanguage] = useState<'en' | 'hi'>('en');
  const [showTruecallerSheet, setShowTruecallerSheet] = useState(false);
  const [showUnavailableSheet, setShowUnavailableSheet] = useState(false);
  const [isTruecallerLoading, setIsTruecallerLoading] = useState(false);
  const [isGoogleLoading, setIsGoogleLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [tcError, setTcError] = useState<string | null>(null);

  const runTruecallerCheck = useCallback(async () => {
    const decision = await resolvePostHintAuthAction();
    if (decision.type === 'OPEN_TRUECALLER_SHEET') {
      setShowUnavailableSheet(false);
      setShowTruecallerSheet(true);
    } else if (decision.type === 'OPEN_UNAVAILABLE_GMAIL_SHEET') {
      setShowTruecallerSheet(false);
      setShowUnavailableSheet(true);
    }
  }, []);

  useSimPhoneHint({
    enabled: phoneDigits.length === 0,
    onDetected: (digits) => {
      setPhoneDigits(digits);
      setErrorMsg(null);
      void runTruecallerCheck();
    },
  });

  const handleGetOtp = () => {
    if (phoneDigits.length !== 10) {
      setErrorMsg('Please enter a valid 10-digit +91 mobile number.');
      return;
    }
    setErrorMsg(null);
    router.push({
      pathname: '/(auth)/otp',
      params: { dialCode: '+91', phone: phoneDigits },
    });
  };

  const handleGoogleSignIn = async () => {
    setErrorMsg(null);
    setTcError(null);
    setShowTruecallerSheet(false);
    setShowUnavailableSheet(false);
    setIsGoogleLoading(true);
    try {
      const result = await signInWithGoogleGmail({
        phoneE164: phoneDigits.length === 10 ? `+91${phoneDigits}` : undefined,
        preferredLanguage: language,
      });
      if (result.hasGoalSelected) {
        router.replace('/(tabs)');
      } else if (featuresConfig.requirePhoneAfterGoogle && phoneDigits.length !== 10) {
        setErrorMsg('Please add your 10-digit +91 contact number to continue.');
      } else {
        router.replace('/(onboarding)/select-goal');
      }
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Google Sign-In failed.');
    } finally {
      setIsGoogleLoading(false);
    }
  };

  const handleTruecallerContinue = async () => {
    setTcError(null);
    setIsTruecallerLoading(true);
    try {
      const result = await verifyWithTruecaller(language);
      setShowTruecallerSheet(false);
      if (result.isNewUser) {
        router.replace('/(auth)/name');
      } else {
        router.replace('/(tabs)');
      }
    } catch (err) {
      setTcError(err instanceof Error ? err.message : 'Truecaller verification failed.');
    } finally {
      setIsTruecallerLoading(false);
    }
  };

  return (
    <SafeAreaView style={[styles.root, { backgroundColor: colors.background }]}>
      <ScrollView
        contentContainerStyle={styles.scroll}
        keyboardShouldPersistTaps="handled"
      >
        <View style={styles.topSection}>
          <View style={styles.heroWrap}>
            <ScallopedHeroBadge variant="login" size={152} />
          </View>

          <View style={styles.headingWrap}>
            <Text style={[styles.heading, { color: colors.textPrimary }]}>
              Please Enter Your
            </Text>
            <View style={styles.headingRow}>
              <Text style={[styles.heading, { color: colors.textPrimary }]}>
                Mobile Number
              </Text>
              <View
                style={[
                  styles.dotsPill,
                  { backgroundColor: colors.pastel.amber.bg, borderColor: colors.textPrimary },
                ]}
              >
                <Text style={[styles.dotsText, { color: colors.textPrimary }]}>•••</Text>
              </View>
            </View>
          </View>

          <View
            style={[
              styles.phoneCard,
              { borderColor: colors.primary, backgroundColor: colors.background },
            ]}
          >
            <View style={styles.prefixBox}>
              <Text style={[styles.prefixText, { color: colors.textSecondary }]}>IN +91</Text>
            </View>
            <View style={[styles.dividerV, { backgroundColor: colors.border }]} />
            <TextInput
              value={phoneDigits}
              onChangeText={(raw) => {
                setPhoneDigits(raw.replace(/\D/g, '').slice(0, 10));
                setErrorMsg(null);
              }}
              placeholder="Enter 10-digit number"
              placeholderTextColor={colors.textSecondary}
              keyboardType="number-pad"
              maxLength={10}
              returnKeyType="done"
              onSubmitEditing={handleGetOtp}
              style={[styles.phoneInput, { color: colors.textPrimary }]}
            />
          </View>

          {errorMsg ? (
            <View style={[styles.errorBox, { backgroundColor: colors.dangerSoft }]}>
              <Text style={[styles.errorText, { color: colors.danger }]}>{errorMsg}</Text>
            </View>
          ) : null}

          <Pressable
            style={[
              styles.otpBtn,
              {
                backgroundColor: phoneDigits.length === 10 ? colors.primary : colors.border,
              },
            ]}
            disabled={phoneDigits.length !== 10 || isGoogleLoading}
            onPress={handleGetOtp}
          >
            <Text style={[styles.otpBtnText, { color: colors.onPrimary }]}>Get OTP</Text>
          </Pressable>

          {featuresConfig.enableGoogleGmailAuth ? (
            <>
              <View style={styles.orRow}>
                <View style={[styles.orLine, { backgroundColor: colors.border }]} />
                <Text style={[styles.orText, { color: colors.textSecondary }]}>OR</Text>
                <View style={[styles.orLine, { backgroundColor: colors.border }]} />
              </View>

              <Pressable
                style={[
                  styles.googleBtn,
                  { backgroundColor: colors.surface, borderColor: colors.border },
                ]}
                disabled={isGoogleLoading}
                onPress={handleGoogleSignIn}
              >
                {isGoogleLoading ? (
                  <ActivityIndicator color={colors.primary} />
                ) : (
                  <View style={styles.googleInner}>
                    <Text style={styles.googleG}>G</Text>
                    <Text style={[styles.googleText, { color: colors.textPrimary }]}>
                      Continue with Google / Gmail
                    </Text>
                  </View>
                )}
              </Pressable>
            </>
          ) : null}
        </View>

        <View style={styles.footer}>
          <View style={[styles.securityStrip, { backgroundColor: colors.securitySkySoft }]}>
            <ShieldAlert size={18} color={colors.securitySky} strokeWidth={2} />
            <Text style={[styles.securityText, { color: colors.textPrimary }]}>
              Never share your login details with unauthorized apps or websites.
            </Text>
          </View>

          <Text style={[styles.legalText, { color: colors.textSecondary }]}>
            By continuing you agree to our{' '}
            <Text
              style={[styles.legalLink, { color: colors.primary }]}
              onPress={() => void Linking.openURL(authConfig.termsUrl)}
            >
              Terms of Use
            </Text>
            {' & '}
            <Text
              style={[styles.legalLink, { color: colors.primary }]}
              onPress={() => void Linking.openURL(authConfig.privacyUrl)}
            >
              Privacy Policy
            </Text>
          </Text>
        </View>
      </ScrollView>

      <TruecallerLoginSheet
        visible={showTruecallerSheet}
        detectedPhone={phoneDigits ? `+91 ${phoneDigits}` : 'Truecaller Account'}
        language={language}
        isLoading={isTruecallerLoading}
        errorMessage={tcError}
        showGmailFallback={featuresConfig.allowTruecallerFallbackToGmail}
        onToggleLanguage={setLanguage}
        onContinue={handleTruecallerContinue}
        onUseAnotherNumber={() => {
          setTcError(null);
          setShowTruecallerSheet(false);
        }}
        onContinueWithGmail={handleGoogleSignIn}
        onClose={() => {
          setTcError(null);
          setShowTruecallerSheet(false);
        }}
      />

      <TruecallerUnavailableSheet
        visible={showUnavailableSheet}
        detectedPhone={phoneDigits ? `+91 ${phoneDigits}` : undefined}
        isGoogleLoading={isGoogleLoading}
        onContinueWithGoogle={handleGoogleSignIn}
        onInstallTruecaller={() => void openInstallTruecaller()}
        onRefreshStatus={() => void runTruecallerCheck()}
        onClose={() => setShowUnavailableSheet(false)}
      />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  scroll: { flexGrow: 1, justifyContent: 'space-between', padding: 24 },
  topSection: { gap: 18 },
  heroWrap: { alignItems: 'center', marginTop: 12 },
  headingWrap: { gap: 4 },
  headingRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  heading: { fontSize: 28, fontWeight: '800' },
  dotsPill: { borderWidth: 1.2, borderRadius: 999, paddingHorizontal: 10, paddingVertical: 3 },
  dotsText: { fontSize: 12, fontWeight: '800', letterSpacing: 2 },
  phoneCard: { flexDirection: 'row', alignItems: 'center', borderWidth: 1.8, borderRadius: 14, paddingHorizontal: 12, minHeight: 54 },
  prefixBox: { paddingRight: 10 },
  prefixText: { fontSize: 15, fontWeight: '700' },
  dividerV: { width: 1, height: 24, marginRight: 12 },
  phoneInput: { flex: 1, fontSize: 16, fontWeight: '600', letterSpacing: 0.8, paddingVertical: 12 },
  errorBox: { borderRadius: 10, padding: 12 },
  errorText: { fontSize: 12, lineHeight: 17 },
  otpBtn: { minHeight: 52, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  otpBtnText: { fontSize: 15, fontWeight: '700' },
  orRow: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  orLine: { flex: 1, height: 1 },
  orText: { fontSize: 11, fontWeight: '700' },
  googleBtn: { minHeight: 52, borderRadius: 12, borderWidth: 1, alignItems: 'center', justifyContent: 'center' },
  googleInner: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  googleG: { fontSize: 18, fontWeight: '800', color: '#4285F4' },
  googleText: { fontSize: 14, fontWeight: '700' },
  footer: { gap: 12, marginTop: 28 },
  securityStrip: { flexDirection: 'row', alignItems: 'center', gap: 10, borderRadius: 12, padding: 12 },
  securityText: { flex: 1, fontSize: 12, lineHeight: 17 },
  legalText: { fontSize: 12, textAlign: 'center', lineHeight: 18 },
  legalLink: { fontWeight: '700' },
});
