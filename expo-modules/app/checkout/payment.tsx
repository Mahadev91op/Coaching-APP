import React, { useEffect, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { fetchPaymentConfig } from '../../src/services/batchService';
import { colors, radii, spacing } from '../../src/theme/tokens';
import { PaymentConfig } from '../../src/types/batch';

const METHODS = [
  { key: 'upi_qr', title: 'Dynamic UPI QR (Scan & Pay)', sub: 'Zero fee • Locked exact amount' },
  { key: 'phonepe', title: 'PhonePe', sub: 'Instant UPI App redirect' },
  { key: 'gpay', title: 'GPay', sub: 'Instant UPI App redirect' },
  { key: 'paytm', title: 'Paytm', sub: 'Instant UPI App redirect' },
];

export default function PaymentMethodsScreen() {
  const { batchId, couponCode, discountInr } = useLocalSearchParams<{
    batchId: string;
    couponCode?: string;
    discountInr?: string;
  }>();
  const [payCfg, setPayCfg] = useState<PaymentConfig | null>(null);

  useEffect(() => {
    fetchPaymentConfig().then(setPayCfg);
  }, []);

  return (
    <View style={styles.root}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} style={styles.iconBtn}>
          <Ionicons name="arrow-back" size={22} color={colors.ink} />
        </Pressable>
        <Text style={styles.headerTitle}>Payment Methods</Text>
      </View>

      <ScrollView contentContainerStyle={styles.content}>
        {METHODS.map((m) => (
          <Pressable
            key={m.key}
            style={styles.row}
            onPress={() =>
              router.push({
                pathname: '/checkout/upi-qr',
                params: {
                  batchId,
                  couponCode: couponCode ?? '',
                  discountInr: discountInr ?? '0',
                },
              })
            }
          >
            <View style={styles.iconWrap}>
              <Ionicons name={m.key === 'upi_qr' ? 'qr-code-outline' : 'wallet-outline'} size={20} color={colors.primary} />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.title}>{m.title}</Text>
              <Text style={styles.sub}>{m.sub}</Text>
            </View>
            <Ionicons name="chevron-forward" size={18} color={colors.muted} />
          </Pressable>
        ))}

        <View style={styles.assured}>
          <Ionicons name="shield-checkmark-outline" size={22} color={colors.success} />
          <View style={{ flex: 1 }}>
            <Text style={styles.assuredTitle}>DevSam Assured Payment</Text>
            <Text style={styles.sub}>Verified manually via UTR • Support: {payCfg?.supportPhone ?? ''}</Text>
          </View>
        </View>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.surface },
  header: { flexDirection: 'row', alignItems: 'center', backgroundColor: colors.background, borderBottomWidth: 1, borderBottomColor: colors.border },
  iconBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  headerTitle: { fontSize: 18, fontWeight: '800', color: colors.ink },
  content: { padding: spacing.lg, gap: spacing.md },
  row: { flexDirection: 'row', alignItems: 'center', gap: spacing.md, backgroundColor: colors.background, borderRadius: radii.lg, borderWidth: 1, borderColor: colors.border, padding: spacing.md },
  iconWrap: { width: 40, height: 40, borderRadius: radii.md, backgroundColor: colors.primarySoft, alignItems: 'center', justifyContent: 'center' },
  title: { fontWeight: '700', color: colors.ink, fontSize: 14 },
  sub: { color: colors.muted, fontSize: 12, marginTop: 2 },
  assured: { flexDirection: 'row', alignItems: 'center', gap: spacing.md, backgroundColor: colors.successSoft, borderRadius: radii.lg, padding: spacing.md },
  assuredTitle: { fontWeight: '800', color: colors.success, fontSize: 14 },
});
