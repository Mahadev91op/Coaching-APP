import React from 'react';
import { ActivityIndicator, Image, Modal, Pressable, StyleSheet, Text, View } from 'react-native';
import { CheckCircle2, Globe } from 'lucide-react-native';
import { useTheme } from '../../context/ThemeContext';
import { clientBrandConfig } from '../../config/themeConfig';

const DEVSAM_LOGO = require('../../../../public/assets/aistudio/devsamp-symbol-color-app-icon-512_02ceb396.png');

interface TruecallerLoginSheetProps {
  visible: boolean;
  detectedPhone: string;
  detectedName?: string;
  language: 'en' | 'hi';
  isLoading?: boolean;
  errorMessage?: string | null;
  showGmailFallback?: boolean;
  onToggleLanguage: (next: 'en' | 'hi') => void;
  onContinue: () => void;
  onUseAnotherNumber: () => void;
  onContinueWithGmail?: () => void;
  onClose: () => void;
}

export function TruecallerLoginSheet({
  visible,
  detectedPhone,
  detectedName,
  language,
  isLoading = false,
  errorMessage,
  showGmailFallback = true,
  onToggleLanguage,
  onContinue,
  onUseAnotherNumber,
  onContinueWithGmail,
  onClose,
}: TruecallerLoginSheetProps) {
  const { colors } = useTheme();
  const isHindi = language === 'hi';

  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose}>
      <Pressable style={[styles.backdrop, { backgroundColor: colors.scrim }]} onPress={onClose}>
        <Pressable
          style={[styles.sheet, { backgroundColor: colors.background, borderColor: colors.border }]}
          onPress={() => undefined}
        >
          <View style={styles.headerRow}>
            <View style={styles.brandRow}>
              <Image
                source={DEVSAM_LOGO}
                style={styles.logoImage}
                accessibilityLabel="DevSam Academy Logo"
              />
              <Text style={[styles.title, { color: colors.textPrimary }]}>
                {isHindi
                  ? `${clientBrandConfig.shortName} में लॉग इन करें`
                  : `Login to ${clientBrandConfig.shortName}`}
              </Text>
            </View>
            <Pressable
              style={[styles.langPill, { backgroundColor: colors.surface, borderColor: colors.border }]}
              onPress={() => onToggleLanguage(isHindi ? 'en' : 'hi')}
              accessibilityLabel="Switch language"
            >
              <Globe size={16} color={colors.primary} strokeWidth={1.75} />
              <Text style={[styles.langLabel, { color: colors.textPrimary }]}>
                {isHindi ? 'हिंदी' : 'EN'}
              </Text>
            </Pressable>
          </View>

          <View style={[styles.profileCard, { backgroundColor: colors.surface, borderColor: colors.border }]}>
            <View style={{ flex: 1 }}>
              <Text style={[styles.name, { color: colors.textPrimary }]}>
                {detectedName?.trim() || (isHindi ? 'Truecaller खाता' : 'Detected SIM Number')}
              </Text>
              <Text style={[styles.phone, { color: colors.textSecondary }]}>{detectedPhone}</Text>
            </View>
            <View style={[styles.verifiedChip, { backgroundColor: colors.accentSoft }]}>
              <CheckCircle2 size={14} color={colors.accent} strokeWidth={2} />
              <Text style={[styles.verifiedText, { color: colors.accent }]}>
                {isHindi ? 'उपलब्ध' : 'Ready'}
              </Text>
            </View>
          </View>

          {errorMessage ? (
            <Text style={[styles.errorText, { color: colors.danger }]}>{errorMessage}</Text>
          ) : null}

          <Pressable
            style={[styles.primaryBtn, { backgroundColor: colors.primary }]}
            onPress={onContinue}
            disabled={isLoading}
          >
            {isLoading ? (
              <ActivityIndicator color={colors.onPrimary} />
            ) : (
              <Text style={[styles.primaryBtnText, { color: colors.onPrimary }]}>
                {isHindi ? 'जारी रखें (CONTINUE)' : 'CONTINUE'}
              </Text>
            )}
          </Pressable>

          <Pressable style={styles.secondaryBtn} onPress={onUseAnotherNumber}>
            <Text style={[styles.secondaryBtnText, { color: colors.primary }]}>
              {isHindi ? 'दूसरा मोबाइल नंबर उपयोग करें' : 'USE ANOTHER MOBILE NUMBER'}
            </Text>
          </Pressable>

          {showGmailFallback && onContinueWithGmail ? (
            <Pressable
              style={[styles.gmailLinkBtn, { borderTopColor: colors.border }]}
              onPress={onContinueWithGmail}
            >
              <Text style={[styles.gmailLinkText, { color: colors.textPrimary }]}>
                {isHindi ? 'या Gmail / Google से जारी रखें' : 'Or continue with Gmail'}
              </Text>
            </Pressable>
          ) : null}

          <Text style={[styles.consent, { color: colors.textSecondary }]}>
            {isHindi
              ? `जारी रखकर, आप ${clientBrandConfig.shortName} के साथ अपनी प्रोफ़ाइल जानकारी साझा करने और गोपनीयता नीति एवं सेवा की शर्तों से सहमत हैं।`
              : `By continuing, you accept to share your profile information with ${clientBrandConfig.shortName} and agree to the Privacy Policy and Terms of Service.`}
          </Text>
        </Pressable>
      </Pressable>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: { flex: 1, justifyContent: 'flex-end' },
  sheet: { borderTopLeftRadius: 24, borderTopRightRadius: 24, borderWidth: 1, padding: 20, gap: 14 },
  headerRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 10 },
  brandRow: { flexDirection: 'row', alignItems: 'center', gap: 10, flex: 1 },
  logoImage: { width: 38, height: 38, borderRadius: 10 },
  title: { fontSize: 16, fontWeight: '700', flexShrink: 1 },
  langPill: { flexDirection: 'row', alignItems: 'center', gap: 6, borderWidth: 1, borderRadius: 999, paddingHorizontal: 10, minHeight: 48 },
  langLabel: { fontSize: 12, fontWeight: '700' },
  profileCard: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', borderWidth: 1, borderRadius: 14, padding: 14, gap: 10 },
  name: { fontSize: 16, fontWeight: '700' },
  phone: { fontSize: 14, marginTop: 2 },
  verifiedChip: { flexDirection: 'row', alignItems: 'center', gap: 4, borderRadius: 999, paddingHorizontal: 8, paddingVertical: 4 },
  verifiedText: { fontSize: 11, fontWeight: '700' },
  errorText: { fontSize: 12, lineHeight: 17 },
  primaryBtn: { minHeight: 52, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  primaryBtnText: { fontSize: 14, fontWeight: '700', letterSpacing: 0.4 },
  secondaryBtn: { minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  secondaryBtnText: { fontSize: 13, fontWeight: '700' },
  gmailLinkBtn: { borderTopWidth: 1, paddingTop: 12, minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  gmailLinkText: { fontSize: 13, fontWeight: '600' },
  consent: { fontSize: 12, lineHeight: 17 },
});
