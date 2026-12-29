import React, { useEffect, useMemo, useState } from 'react';
import {
  ActivityIndicator,
  Linking,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import QRCode from 'react-native-qrcode-svg';
import { fetchBatchById, fetchPaymentConfig } from '../../src/services/batchService';
import { buildUpiIntentUri, submitUpiOrder } from '../../src/services/checkoutService';
import { colors, radii, spacing } from '../../src/theme/tokens';
import { BatchItem, OrderSubmissionResult, PaymentConfig } from '../../src/types/batch';

export default function DynamicUpiQrScreen() {
  const { batchId, couponCode, discountInr } = useLocalSearchParams<{
    batchId: string;
    couponCode?: string;
    discountInr?: string;
  }>();
  const [batch, setBatch] = useState<BatchItem | null>(null);
  const [paymentConfig, setPaymentConfig] = useState<PaymentConfig | null>(null);
  const [orderCode] = useState(() => `DSA-${Math.random().toString(36).slice(2, 8).toUpperCase()}`);
  const [remaining, setRemaining] = useState(600);
  const [utr, setUtr] = useState('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [receipt, setReceipt] = useState<OrderSubmissionResult | null>(null);

  useEffect(() => {
    if (!batchId) return;
    Promise.all([fetchBatchById(batchId), fetchPaymentConfig()]).then(([b, cfg]) => {
      setBatch(b);
      setPaymentConfig(cfg);
      setRemaining(cfg.timerSeconds || 600);
    });
  }, [batchId]);

  useEffect(() => {
    if (receipt || remaining <= 0) return;
    const t = setInterval(() => setRemaining((s) => Math.max(0, s - 1)), 1000);
    return () => clearInterval(t);
  }, [receipt, remaining]);

  const discount = Math.max(0, Number(discountInr ?? 0));
  const finalAmount = batch ? Math.max(0, batch.salePriceInr - discount) : 0;

  const upiUri = useMemo(() => {
    if (!paymentConfig || !batch) return '';
    return buildUpiIntentUri({
      upiId: paymentConfig.upiId,
      merchantName: paymentConfig.merchantName,
      amountInr: finalAmount,
      orderCode,
      note: batch.classTag,
    });
  }, [paymentConfig, batch, finalAmount, orderCode]);

  async function handleSubmitUtr() {
    if (!batch || !paymentConfig || submitting) return;
    setSubmitting(true);
    setErrorMsg(null);
    try {
      const res = await submitUpiOrder({
        batch,
        paymentConfig,
        orderCode,
        couponCode: couponCode || null,
        discountInr: discount,
        utrNumber: utr,
      });
      setReceipt(res);
    } catch (e: unknown) {
      setErrorMsg(e instanceof Error ? e.message : 'Failed to submit order.');
    } finally {
      setSubmitting(false);
    }
  }

  if (!batch || !paymentConfig) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={colors.primary} />
      </View>
    );
  }

  const mins = String(Math.floor(remaining / 60)).padStart(2, '0');
  const secs = String(remaining % 60).padStart(2, '0');
  const progressPct = Math.max(0, Math.min(100, (remaining / (paymentConfig.timerSeconds || 600)) * 100));

  if (receipt) {
    return (
      <View style={styles.center}>
        <Ionicons name="checkmark-circle" size={58} color={colors.success} />
        <Text style={styles.receiptTitle}>Order Pending Verification</Text>
        <Text style={styles.meta}>Order {receipt.orderCode} • UTR {receipt.utrNumber}</Text>
        <Text style={styles.meta}>Amount ₹{receipt.finalAmountInr} • Status: {receipt.status}</Text>
        <Pressable style={styles.cta} onPress={() => router.replace('/(tabs)/classes')}>
          <Text style={styles.ctaText}>Go to Classes</Text>
        </Pressable>
      </View>
    );
  }

  return (
    <View style={styles.root}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} style={styles.iconBtn}>
          <Ionicons name="arrow-back" size={22} color={colors.ink} />
        </Pressable>
        <Text style={styles.headerTitle}>Scan & Pay via UPI QR</Text>
      </View>

      <ScrollView contentContainerStyle={styles.content}>
        <View style={styles.timerCard}>
          <View style={styles.timerTop}>
            <Text style={styles.timerLabel}>Approve payment within</Text>
            <Text style={styles.timerValue}>{mins}:{secs}</Text>
          </View>
          <View style={styles.progressTrack}>
            <View style={[styles.progressFill, { width: `${progressPct}%` }]} />
          </View>
        </View>

        <View style={styles.qrCard}>
          <Text style={styles.amount}>₹{finalAmount}.00</Text>
          <Text style={styles.meta}>Scan using PhonePe, GPay, Paytm or any UPI App</Text>
          <View style={styles.qrBox}>
            <QRCode value={upiUri} size={200} />
          </View>
          <Text style={styles.upiText}>{paymentConfig.upiId}</Text>
          <Pressable style={styles.outlineBtn} onPress={() => Linking.openURL(upiUri)}>
            <Text style={styles.outlineText}>Open UPI App to Pay</Text>
          </Pressable>
        </View>

        <View style={styles.formCard}>
          <Text style={styles.formTitle}>I Have Paid — Submit UTR / Ref ID</Text>
          <TextInput
            value={utr}
            onChangeText={(t) => setUtr(t.replace(/[^a-zA-Z0-9]/g, '').toUpperCase().slice(0, 22))}
            placeholder="12–22 char UTR Number"
            placeholderTextColor={colors.muted}
            style={styles.input}
          />
          {errorMsg ? <Text style={styles.err}>{errorMsg}</Text> : null}
          <Pressable style={styles.submitBtn} onPress={handleSubmitUtr} disabled={submitting}>
            <Text style={styles.ctaText}>{submitting ? 'Submitting...' : 'Verify Payment & Submit'}</Text>
          </Pressable>
        </View>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: spacing.xl, gap: spacing.sm, backgroundColor: colors.background },
  header: { flexDirection: 'row', alignItems: 'center', borderBottomWidth: 1, borderBottomColor: colors.border },
  iconBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  headerTitle: { fontSize: 18, fontWeight: '800', color: colors.ink },
  content: { padding: spacing.lg, gap: spacing.md },
  timerCard: { backgroundColor: colors.warningSoft, borderRadius: radii.md, padding: spacing.md, gap: spacing.sm },
  timerTop: { flexDirection: 'row', justifyContent: 'space-between' },
  timerLabel: { color: colors.warning, fontWeight: '700' },
  timerValue: { color: colors.warning, fontWeight: '800', fontSize: 16 },
  progressTrack: { height: 6, borderRadius: radii.pill, backgroundColor: colors.background, overflow: 'hidden' },
  progressFill: { height: '100%', backgroundColor: colors.success },
  qrCard: { alignItems: 'center', borderWidth: 1, borderColor: colors.border, borderRadius: radii.lg, padding: spacing.lg, gap: spacing.sm },
  amount: { fontSize: 28, fontWeight: '800', color: colors.primary },
  meta: { color: colors.muted, fontSize: 12, textAlign: 'center' },
  qrBox: { padding: spacing.md, borderRadius: radii.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.background },
  upiText: { color: colors.primary, fontWeight: '700', fontSize: 14 },
  outlineBtn: { borderWidth: 1, borderColor: colors.primary, borderRadius: radii.md, paddingHorizontal: spacing.xl, paddingVertical: spacing.md },
  outlineText: { color: colors.primary, fontWeight: '700' },
  formCard: { backgroundColor: colors.surface, borderRadius: radii.lg, borderWidth: 1, borderColor: colors.border, padding: spacing.md, gap: spacing.sm },
  formTitle: { fontWeight: '800', color: colors.ink, fontSize: 15 },
  input: { borderWidth: 1, borderColor: colors.border, borderRadius: radii.md, backgroundColor: colors.background, paddingHorizontal: spacing.md, height: 48, color: colors.ink },
  err: { color: colors.danger, fontSize: 12 },
  submitBtn: { backgroundColor: colors.success, borderRadius: radii.md, alignItems: 'center', paddingVertical: spacing.md },
  cta: { backgroundColor: colors.primary, borderRadius: radii.md, paddingHorizontal: spacing.xl, paddingVertical: spacing.md, marginTop: spacing.md },
  ctaText: { color: colors.onPrimary, fontWeight: '800' },
  receiptTitle: { fontSize: 20, fontWeight: '800', color: colors.ink },
});
