import React from 'react';
import { ActivityIndicator, Image, Modal, Pressable, StyleSheet, Text, View } from 'react-native';
import { RefreshCw } from 'lucide-react-native';
import { useTheme } from '../../context/ThemeContext';
import { clientBrandConfig } from '../../config/themeConfig';

const DEVSAM_LOGO = require('../../../../public/assets/aistudio/devsamp-symbol-color-app-icon-512_02ceb396.png');

interface TruecallerUnavailableSheetProps {
  visible: boolean;
  detectedPhone?: string;
  isGoogleLoading?: boolean;
  onContinueWithGoogle: () => void;
  onInstallTruecaller: () => void;
  onRefreshStatus: () => void;
  onClose: () => void;
}

export function TruecallerUnavailableSheet({
  visible,
  detectedPhone,
  isGoogleLoading = false,
  onContinueWithGoogle,
  onInstallTruecaller,
  onRefreshStatus,
  onClose,
}: TruecallerUnavailableSheetProps) {
  const { colors } = useTheme();

  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose}>
      <Pressable style={[styles.backdrop, { backgroundColor: colors.scrim }]} onPress={onClose}>
        <Pressable
          style={[styles.sheet, { backgroundColor: colors.background, borderColor: colors.border }]}
          onPress={() => undefined}
        >
          <View style={styles.brandRow}>
            <Image
              source={DEVSAM_LOGO}
              style={styles.logoImage}
              accessibilityLabel="DevSam Academy Logo"
            />
            <View style={{ flex: 1 }}>
              <Text style={[styles.title, { color: colors.textPrimary }]}>
                {`Sign in to ${clientBrandConfig.shortName}`}
              </Text>
              {detectedPhone ? (
                <Text style={[styles.simText, { color: colors.accent }]}>
                  {`SIM detected: ${detectedPhone}`}
                </Text>
              ) : null}
            </View>
          </View>

          <Text style={[styles.body, { color: colors.textSecondary }]}>
            Truecaller isn&apos;t installed on this phone. Sign in with your Gmail / Google account in 1 tap, or install Truecaller.
          </Text>

          <Pressable
            style={[styles.primaryBtn, { backgroundColor: colors.primary }]}
            onPress={onContinueWithGoogle}
            disabled={isGoogleLoading}
          >
            {isGoogleLoading ? (
              <ActivityIndicator color={colors.onPrimary} />
            ) : (
              <View style={styles.btnInner}>
                <View style={[styles.gBadge, { backgroundColor: colors.background }]}>
                  <Text style={styles.gText}>G</Text>
                </View>
                <Text style={[styles.primaryBtnText, { color: colors.onPrimary }]}>
                  Continue with Google / Gmail
                </Text>
              </View>
            )}
          </Pressable>

          <Pressable
            style={[styles.outlineBtn, { borderColor: colors.border, backgroundColor: colors.surface }]}
            onPress={onInstallTruecaller}
          >
            <Text style={[styles.outlineBtnText, { color: colors.textPrimary }]}>
              Install Truecaller
            </Text>
          </Pressable>

          <Pressable style={styles.refreshBtn} onPress={onRefreshStatus}>
            <RefreshCw size={15} color={colors.primary} strokeWidth={2} />
            <Text style={[styles.refreshText, { color: colors.primary }]}>
              I Installed Truecaller — Refresh Status
            </Text>
          </Pressable>
        </Pressable>
      </Pressable>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: { flex: 1, justifyContent: 'flex-end' },
  sheet: { borderTopLeftRadius: 24, borderTopRightRadius: 24, borderWidth: 1, padding: 20, gap: 14 },
  brandRow: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  logoImage: { width: 40, height: 40, borderRadius: 10 },
  title: { fontSize: 17, fontWeight: '700' },
  simText: { fontSize: 12, fontWeight: '600', marginTop: 2 },
  body: { fontSize: 14, lineHeight: 20 },
  primaryBtn: { minHeight: 52, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  btnInner: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  gBadge: { width: 24, height: 24, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  gText: { fontSize: 14, fontWeight: '800', color: '#4285F4' },
  primaryBtnText: { fontSize: 15, fontWeight: '700' },
  outlineBtn: { minHeight: 48, borderRadius: 12, borderWidth: 1, alignItems: 'center', justifyContent: 'center' },
  outlineBtnText: { fontSize: 14, fontWeight: '700' },
  refreshBtn: { minHeight: 48, flexDirection: 'row', gap: 6, alignItems: 'center', justifyContent: 'center' },
  refreshText: { fontSize: 13, fontWeight: '700' },
});
