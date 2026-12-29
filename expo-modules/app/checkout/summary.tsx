import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Image,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { fetchBatchById } from '../../src/services/batchService';
import { colors, radii, spacing } from '../../src/theme/tokens';
import { BatchItem } from '../../src/types/batch';

export default function OrderSummaryScreen() {
  const { batchId, couponCode, discountInr } = useLocalSearchParams<{
    batchId: string;
    couponCode?: string;
    discountInr?: string;
  }>();
  const [batch, setBatch] = useState<BatchItem | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!batchId) return;
    fetchBatchById(batchId).then((b) => {
      setBatch(b);
      setLoading(false);
    });
  }, [batchId]);

  if (loading || !batch) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={colors.primary} />
      </View>
    );
  }

  const couponDiscount = Math.max(0, Number(discountInr ?? 0));
  const itemDiscount = Math.max(0, batch.mrpInr - batch.salePriceInr);
  const finalAmount = Math.max(0, batch.salePriceInr - couponDiscount);

  return (
    <View style={styles.root}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} style={styles.iconBtn}>
          <Ionicons name="arrow-back" size={22} color={colors.ink} />
        </Pressable>
        <Text style={styles.headerTitle}>Order Summary</Text>
      </View>

      <ScrollView contentContainerStyle={styles.content}>
        <View style={styles.card}>
          <Text style={styles.label}>Items in Cart (1)</Text>
          <View style={styles.itemRow}>
            {batch.bannerUrl ? <Image source={{ uri: batch.bannerUrl }} style={styles.thumb} /> : <View style={styles.thumb} />}
            <View style={{ flex: 1 }}>
              <Text style={styles.itemTitle} numberOfLines={2}>{batch.title}</Text>
              <Text style={styles.meta}>{batch.classTag} • {batch.medium}</Text>
              <Text style={styles.itemPrice}>₹{batch.salePriceInr}</Text>
            </View>
          </View>
        </View>

        <Pressable
          style={[styles.couponRow, couponCode ? styles.couponApplied : null]}
          onPress={() =>
            router.push({
              pathname: '/checkout/coupons',
              params: { batchId: batch.id, salePriceInr: String(batch.salePriceInr) },
            })
          }
        >
          <Ionicons name={couponCode ? 'checkmark-circle' : 'pricetag-outline'} size={22} color={couponCode ? colors.success : colors.primary} />
          <View style={{ flex: 1 }}>
            <Text style={[styles.couponTitle, couponCode ? { color: colors.success } : null]}>
              {couponCode ? `${couponCode} Applied!` : 'Apply Code / Coupon'}
            </Text>
            <Text style={styles.meta}>
              {couponCode ? `Extra ₹${couponDiscount} discount applied` : 'Use Admin coupons or 50% referral code'}
            </Text>
          </View>
          <Ionicons name="chevron-forward" size={18} color={colors.muted} />
        </Pressable>

        <View style={styles.card}>
          <Text style={styles.sectionTitle}>Payment Summary</Text>
          <PriceLine label="Price (1 item)" value={`₹${batch.mrpInr}`} />
          <PriceLine label="Item Discount" value={`-₹${itemDiscount}`} success />
          <PriceLine label="Delivery Charges" value="₹0" success />
          {couponDiscount > 0 ? <PriceLine label={`Coupon (${couponCode})`} value={`-₹${couponDiscount}`} success /> : null}
          <View style={styles.divider} />
          <View style={styles.totalRow}>
            <Text style={styles.totalLabel}>Total Amount</Text>
            <Text style={styles.totalVal}>₹{finalAmount}</Text>
          </View>
        </View>
      </ScrollView>

      <View style={styles.bottomBar}>
        <View>
          <Text style={styles.totalVal}>₹{finalAmount}</Text>
          <Text style={styles.meta}>Inclusive of all taxes</Text>
        </View>
        <Pressable
          style={styles.cta}
          onPress={() =>
            router.push({
              pathname: '/checkout/payment',
              params: {
                batchId: batch.id,
                couponCode: couponCode ?? '',
                discountInr: String(couponDiscount),
              },
            })
          }
        >
          <Text style={styles.ctaText}>PROCEED TO BUY</Text>
        </Pressable>
      </View>
    </View>
  );
}

function PriceLine({ label, value, success }: { label: string; value: string; success?: boolean }) {
  return (
    <View style={styles.priceLine}>
      <Text style={styles.meta}>{label}</Text>
      <Text style={[styles.priceVal, success && { color: colors.success }]}>{value}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.surface },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.background },
  header: { flexDirection: 'row', alignItems: 'center', backgroundColor: colors.background, borderBottomWidth: 1, borderBottomColor: colors.border },
  iconBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  headerTitle: { fontSize: 18, fontWeight: '800', color: colors.ink },
  content: { padding: spacing.lg, gap: spacing.md },
  card: { backgroundColor: colors.background, borderRadius: radii.lg, borderWidth: 1, borderColor: colors.border, padding: spacing.md, gap: spacing.sm },
  label: { color: colors.muted, fontWeight: '700', fontSize: 13 },
  itemRow: { flexDirection: 'row', gap: spacing.md, alignItems: 'center' },
  thumb: { width: 84, height: 60, borderRadius: radii.sm, backgroundColor: colors.primarySoft },
  itemTitle: { fontWeight: '700', color: colors.ink, fontSize: 14 },
  itemPrice: { fontWeight: '800', color: colors.ink, fontSize: 16, marginTop: 2 },
  meta: { color: colors.muted, fontSize: 12 },
  couponRow: { flexDirection: 'row', alignItems: 'center', gap: spacing.md, backgroundColor: colors.background, borderRadius: radii.lg, borderWidth: 1, borderColor: colors.border, padding: spacing.md },
  couponApplied: { borderColor: colors.success },
  couponTitle: { fontWeight: '700', color: colors.ink, fontSize: 14 },
  sectionTitle: { fontWeight: '800', color: colors.ink, fontSize: 16 },
  priceLine: { flexDirection: 'row', justifyContent: 'space-between' },
  priceVal: { fontWeight: '600', color: colors.ink, fontSize: 13 },
  divider: { height: 1, backgroundColor: colors.border, marginVertical: spacing.xs },
  totalRow: { flexDirection: 'row', justifyContent: 'space-between' },
  totalLabel: { fontWeight: '800', fontSize: 16, color: colors.ink },
  totalVal: { fontWeight: '800', fontSize: 18, color: colors.primary },
  bottomBar: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', backgroundColor: colors.background, borderTopWidth: 1, borderTopColor: colors.border, padding: spacing.lg },
  cta: { backgroundColor: colors.primary, borderRadius: radii.md, paddingHorizontal: spacing.xl, paddingVertical: spacing.md },
  ctaText: { color: colors.onPrimary, fontWeight: '800', fontSize: 14 },
});
