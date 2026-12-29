import React, { useEffect, useState } from 'react';
import {
  FlatList,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { fetchCoupons } from '../../src/services/batchService';
import { validateCouponOrReferral } from '../../src/services/checkoutService';
import { colors, radii, spacing } from '../../src/theme/tokens';
import { CouponItem } from '../../src/types/batch';

export default function ApplyCouponScreen() {
  const { batchId, salePriceInr } = useLocalSearchParams<{ batchId: string; salePriceInr: string }>();
  const [coupons, setCoupons] = useState<CouponItem[]>([]);
  const [codeInput, setCodeInput] = useState('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const amount = Number(salePriceInr ?? 0);

  useEffect(() => {
    fetchCoupons().then(setCoupons);
  }, []);

  async function apply(raw: string) {
    setErrorMsg(null);
    try {
      const res = await validateCouponOrReferral(raw, amount);
      router.replace({
        pathname: '/checkout/summary',
        params: { batchId, couponCode: res.code, discountInr: String(res.discountInr) },
      });
    } catch (e: unknown) {
      setErrorMsg(e instanceof Error ? e.message : 'Invalid coupon code.');
    }
  }

  return (
    <View style={styles.root}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} style={styles.iconBtn}>
          <Ionicons name="arrow-back" size={22} color={colors.ink} />
        </Pressable>
        <Text style={styles.headerTitle}>Apply Coupon</Text>
      </View>

      <View style={styles.inputRow}>
        <TextInput
          value={codeInput}
          onChangeText={(t) => setCodeInput(t.toUpperCase())}
          placeholder="Enter Coupon or Referral Code"
          placeholderTextColor={colors.muted}
          autoCapitalize="characters"
          style={styles.input}
        />
        <Pressable style={styles.applyBtn} onPress={() => apply(codeInput)}>
          <Text style={styles.applyText}>Apply</Text>
        </Pressable>
      </View>
      {errorMsg ? <Text style={styles.err}>{errorMsg}</Text> : null}

      <FlatList
        data={coupons}
        keyExtractor={(c) => c.code}
        contentContainerStyle={styles.list}
        ListEmptyComponent={
          <View style={styles.empty}>
            <Ionicons name="search-outline" size={44} color={colors.muted} />
            <Text style={styles.emptyTitle}>No coupons found</Text>
            <Text style={styles.emptySub}>Enter a friend&apos;s 50% referral code above.</Text>
          </View>
        }
        renderItem={({ item }) => (
          <View style={styles.card}>
            <View style={{ flex: 1 }}>
              <Text style={styles.codeBadge}>{item.code}</Text>
              <Text style={styles.desc}>{item.description}</Text>
            </View>
            <Pressable onPress={() => apply(item.code)}>
              <Text style={styles.applyLink}>APPLY</Text>
            </Pressable>
          </View>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  header: { flexDirection: 'row', alignItems: 'center', borderBottomWidth: 1, borderBottomColor: colors.border },
  iconBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  headerTitle: { fontSize: 18, fontWeight: '800', color: colors.ink },
  inputRow: { flexDirection: 'row', padding: spacing.lg, gap: spacing.sm },
  input: { flex: 1, borderWidth: 1, borderColor: colors.border, borderRadius: radii.md, paddingHorizontal: spacing.md, color: colors.ink, height: 48 },
  applyBtn: { backgroundColor: colors.primary, borderRadius: radii.md, justifyContent: 'center', paddingHorizontal: spacing.lg },
  applyText: { color: colors.onPrimary, fontWeight: '800' },
  err: { color: colors.danger, paddingHorizontal: spacing.lg, fontSize: 13 },
  list: { padding: spacing.lg, gap: spacing.md },
  card: { flexDirection: 'row', alignItems: 'center', borderWidth: 1, borderColor: colors.border, borderRadius: radii.lg, padding: spacing.md, gap: spacing.md },
  codeBadge: { color: colors.success, fontWeight: '800', fontSize: 14 },
  desc: { color: colors.muted, fontSize: 12, marginTop: 4 },
  applyLink: { color: colors.primary, fontWeight: '800' },
  empty: { alignItems: 'center', paddingVertical: 48, gap: spacing.xs },
  emptyTitle: { fontWeight: '700', fontSize: 16, color: colors.ink },
  emptySub: { color: colors.muted, fontSize: 13 },
});
