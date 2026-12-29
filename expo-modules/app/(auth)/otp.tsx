import React, { useEffect, useState } from 'react';
import { Pressable, SafeAreaView, StyleSheet, Text, TextInput, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Pencil } from 'lucide-react-native';
import { useTheme } from '../../src/context/ThemeContext';
import { ScallopedHeroBadge } from '../../src/components/auth/ScallopedHeroBadge';

export default function OtpScreen() {
  const { colors } = useTheme();
  const { dialCode = '+91', phone = '' } = useLocalSearchParams<{ dialCode?: string; phone?: string }>();
  const [otp, setOtp] = useState('');
  const [secondsLeft, setSecondsLeft] = useState(35);

  useEffect(() => {
    if (secondsLeft <= 0) return;
    const timer = setTimeout(() => setSecondsLeft((s) => s - 1), 1000);
    return () => clearTimeout(timer);
  }, [secondsLeft]);

  const handleOtpChange = (raw: string) => {
    const clean = raw.replace(/\D/g, '').slice(0, 6);
    setOtp(clean);
    if (clean.length === 6) {
      router.replace('/(auth)/name');
    }
  };

  return (
    <SafeAreaView style={[styles.root, { backgroundColor: colors.background }]}>
      <View style={styles.content}>
        <ScallopedHeroBadge variant="otp" size={152} />

        <View style={styles.headingRow}>
          <Text style={[styles.heading, { color: colors.textPrimary }]}>Enter OTP</Text>
          <View style={[styles.pill, { backgroundColor: colors.accent, borderColor: colors.textPrimary }]}>
            <Text style={[styles.pillText, { color: colors.background }]}>∗∗∗</Text>
          </View>
        </View>

        <View style={styles.subRow}>
          <Text style={[styles.subText, { color: colors.textSecondary }]}>6 digit SMS code sent to </Text>
          <Text style={[styles.phoneText, { color: colors.primary }]}>{`${dialCode} ${phone}`}</Text>
          <Pressable
            style={styles.editBtn}
            onPress={() => router.back()}
            accessibilityLabel="Edit mobile number"
          >
            <Pencil size={16} color={colors.primary} strokeWidth={1.9} />
          </Pressable>
        </View>

        <View style={styles.boxWrap}>
          <View style={styles.boxesRow}>
            {[0, 1, 2, 3, 4, 5].map((idx) => {
              const active = idx === Math.min(otp.length, 5);
              return (
                <View
                  key={idx}
                  style={[
                    styles.digitBox,
                    {
                      borderColor: active ? colors.primary : colors.border,
                      borderWidth: active ? 2 : 1,
                      backgroundColor: colors.background,
                    },
                  ]}
                >
                  <Text style={[styles.digitText, { color: colors.textPrimary }]}>
                    {otp[idx] ?? (active ? '|' : '')}
                  </Text>
                </View>
              );
            })}
          </View>
          <TextInput
            value={otp}
            onChangeText={handleOtpChange}
            keyboardType="number-pad"
            maxLength={6}
            autoFocus
            style={styles.hiddenInput}
          />
        </View>

        <View style={styles.timerRow}>
          {secondsLeft > 0 ? (
            <Text style={[styles.timerText, { color: colors.textPrimary }]}>
              {`0:${String(secondsLeft).padStart(2, '0')}`}
            </Text>
          ) : (
            <Pressable onPress={() => { setOtp(''); setSecondsLeft(35); }} style={{ minHeight: 48, justifyContent: 'center' }}>
              <Text style={{ color: colors.primary, fontWeight: '700' }}>Resend OTP</Text>
            </Pressable>
          )}
        </View>

        <Pressable
          style={[
            styles.verifyBtn,
            { backgroundColor: otp.length === 6 ? colors.primary : colors.border },
          ]}
          disabled={otp.length !== 6}
          onPress={() => router.replace('/(auth)/name')}
        >
          <Text style={[styles.verifyBtnText, { color: colors.onPrimary }]}>Verify OTP</Text>
        </Pressable>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  content: { flex: 1, padding: 24, gap: 18, paddingTop: 32 },
  headingRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  heading: { fontSize: 28, fontWeight: '800' },
  pill: { borderWidth: 1.2, borderRadius: 999, paddingHorizontal: 10, paddingVertical: 3 },
  pillText: { fontSize: 12, fontWeight: '800', letterSpacing: 2 },
  subRow: { flexDirection: 'row', alignItems: 'center', flexWrap: 'wrap' },
  subText: { fontSize: 14 },
  phoneText: { fontSize: 14, fontWeight: '700' },
  editBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  boxWrap: { position: 'relative', height: 60 },
  boxesRow: { flexDirection: 'row', gap: 8 },
  digitBox: { flex: 1, height: 60, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  digitText: { fontSize: 22, fontWeight: '700' },
  hiddenInput: { ...StyleSheet.absoluteFillObject, opacity: 0.01 },
  timerRow: { flexDirection: 'row', alignItems: 'center' },
  timerText: { fontSize: 14, fontWeight: '600' },
  verifyBtn: { minHeight: 52, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  verifyBtnText: { fontSize: 15, fontWeight: '700' },
});
