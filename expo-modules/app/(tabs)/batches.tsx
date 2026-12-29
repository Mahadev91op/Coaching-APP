import React, { useEffect, useMemo, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Image,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { router } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { featuresConfig } from '../../src/config/featuresConfig';
import { fetchBatches } from '../../src/services/batchService';
import { colors, radii, spacing } from '../../src/theme/tokens';
import { BatchItem } from '../../src/types/batch';

export default function BatchesScreen() {
  const [batches, setBatches] = useState<BatchItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [activeGoalLabel] = useState('12th - Arts - Bihar Board');

  useEffect(() => {
    let mounted = true;
    fetchBatches(activeGoalLabel).then((items) => {
      if (mounted) {
        setBatches(items);
        setLoading(false);
      }
    });
    return () => {
      mounted = false;
    };
  }, [activeGoalLabel]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return batches;
    return batches.filter(
      (b) =>
        b.title.toLowerCase().includes(q) ||
        b.board.toLowerCase().includes(q) ||
        b.classTag.toLowerCase().includes(q) ||
        b.medium.toLowerCase().includes(q)
    );
  }, [batches, search]);

  return (
    <View style={styles.root}>
      {/* Top Bar */}
      <View style={styles.topBar}>
        <Pressable onPress={() => router.push('/(tabs)/profile')} style={styles.iconBtn}>
          <Ionicons name="menu-outline" size={24} color={colors.ink} />
        </Pressable>
        <View style={styles.searchBox}>
          <Ionicons name="search-outline" size={18} color={colors.muted} />
          <TextInput
            value={search}
            onChangeText={setSearch}
            placeholder="Search batches, boards, subjects..."
            placeholderTextColor={colors.muted}
            style={styles.searchInput}
          />
        </View>
        <Pressable onPress={() => router.push('/batch/announcements')} style={styles.iconBtn}>
          <Ionicons name="notifications-outline" size={22} color={colors.ink} />
        </Pressable>
      </View>

      {/* Goal Chip */}
      <Pressable onPress={() => router.push('/(onboarding)/select-goal')} style={styles.goalBar}>
        <View style={styles.goalLeft}>
          <View style={styles.goalDot} />
          <Text numberOfLines={1} style={styles.goalText}>{activeGoalLabel}</Text>
        </View>
        <Text style={styles.changeText}>Change</Text>
      </Pressable>

      <FlatList
        data={filtered}
        keyExtractor={(item) => item.id}
        contentContainerStyle={styles.listContent}
        ListHeaderComponent={
          <View>
            {featuresConfig.enableQuickStrip ? (
              <View style={styles.stripSection}>
                <Text style={styles.sectionTitle}>Explore DevSam Academy</Text>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.stripRow}>
                  {featuresConfig.showNotesStore ? (
                    <Pressable style={styles.quickTile} onPress={() => router.push('/(tabs)/notes')}>
                      <Ionicons name="book-outline" size={22} color={colors.teal} />
                      <Text style={styles.quickLabel}>Notes Store</Text>
                    </Pressable>
                  ) : null}
                  {featuresConfig.showTestSeries ? (
                    <Pressable
                      style={styles.quickTile}
                      onPress={() => batches[0] && router.push(`/batch/${batches[0].id}`)}
                    >
                      <Ionicons name="clipboard-outline" size={22} color={colors.lavender} />
                      <Text style={styles.quickLabel}>Test Series</Text>
                    </Pressable>
                  ) : null}
                  {featuresConfig.showFreeClasses ? (
                    <Pressable style={styles.quickTile} onPress={() => router.push('/(tabs)/classes')}>
                      <Ionicons name="play-circle-outline" size={22} color={colors.mint} />
                      <Text style={styles.quickLabel}>Free Classes</Text>
                    </Pressable>
                  ) : null}
                </ScrollView>
              </View>
            ) : null}
            <View style={styles.countHeader}>
              <Text style={styles.sectionTitle}>All Courses</Text>
              <Text style={styles.countText}>{filtered.length} courses available</Text>
            </View>
          </View>
        }
        ListEmptyComponent={
          loading ? (
            <ActivityIndicator size="large" color={colors.primary} style={{ marginTop: 40 }} />
          ) : (
            <View style={styles.emptyBox}>
              <Ionicons name="school-outline" size={44} color={colors.muted} />
              <Text style={styles.emptyTitle}>No matching batches found</Text>
              <Text style={styles.emptySub}>Pull fresh data from Firestore or adjust your search.</Text>
            </View>
          )
        }
        renderItem={({ item }) => {
          const pctOff =
            item.mrpInr > item.salePriceInr
              ? Math.round(((item.mrpInr - item.salePriceInr) / item.mrpInr) * 100)
              : 0;
          return (
            <Pressable style={styles.card} onPress={() => router.push(`/batch/${item.id}`)}>
              {item.bannerUrl ? (
                <Image source={{ uri: item.bannerUrl }} style={styles.banner} resizeMode="cover" />
              ) : (
                <View style={[styles.banner, styles.bannerFallback]} />
              )}
              <View style={styles.cardBody}>
                <View style={styles.tagRow}>
                  <Text style={styles.classTag}>{item.classTag}</Text>
                  <View style={styles.mediumPill}>
                    <Text style={styles.mediumText}>{item.medium}</Text>
                  </View>
                </View>
                <Text style={styles.cardTitle} numberOfLines={2}>{item.title}</Text>
                <Text style={styles.cardMeta}>{item.board} • {item.startDateLabel}</Text>
                <View style={styles.priceRow}>
                  <View>
                    <View style={styles.inlineRow}>
                      <Text style={styles.salePrice}>₹{item.salePriceInr}</Text>
                      {item.mrpInr > item.salePriceInr ? (
                        <Text style={styles.mrpPrice}>₹{item.mrpInr}</Text>
                      ) : null}
                    </View>
                    {pctOff > 0 ? <Text style={styles.offBadge}>{pctOff}% OFF</Text> : null}
                  </View>
                  <View style={styles.inlineRow}>
                    <Pressable
                      style={styles.buyBtn}
                      onPress={() =>
                        router.push({ pathname: '/checkout/summary', params: { batchId: item.id } })
                      }
                    >
                      <Text style={styles.buyBtnText}>Buy Now</Text>
                    </Pressable>
                    <Ionicons name="chevron-forward" size={20} color={colors.ink} style={{ marginLeft: 8 }} />
                  </View>
                </View>
              </View>
            </Pressable>
          );
        }}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  topBar: { flexDirection: 'row', alignItems: 'center', padding: spacing.sm, gap: spacing.xs },
  iconBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  searchBox: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: colors.surface,
    borderColor: colors.border,
    borderWidth: 1,
    borderRadius: radii.md,
    paddingHorizontal: spacing.md,
    height: 44,
    gap: spacing.sm,
  },
  searchInput: { flex: 1, color: colors.ink, fontSize: 14 },
  goalBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    backgroundColor: colors.primarySoft,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  goalLeft: { flexDirection: 'row', alignItems: 'center', flex: 1, gap: spacing.sm },
  goalDot: { width: 10, height: 10, borderRadius: radii.pill, backgroundColor: colors.primary },
  goalText: { fontWeight: '700', fontSize: 14, color: colors.ink },
  changeText: { fontWeight: '700', fontSize: 14, color: colors.primary },
  listContent: { paddingBottom: spacing.xl },
  stripSection: { paddingTop: spacing.lg },
  sectionTitle: { fontSize: 18, fontWeight: '800', color: colors.ink, paddingHorizontal: spacing.lg },
  stripRow: { paddingHorizontal: spacing.lg, paddingVertical: spacing.md, gap: spacing.md },
  quickTile: {
    width: 96,
    paddingVertical: spacing.md,
    alignItems: 'center',
    borderRadius: radii.md,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.background,
    gap: spacing.xs,
  },
  quickLabel: { fontSize: 12, fontWeight: '600', color: colors.ink },
  countHeader: { paddingHorizontal: spacing.lg, paddingVertical: spacing.sm },
  countText: { fontSize: 13, color: colors.muted, marginTop: 2 },
  card: {
    marginHorizontal: spacing.lg,
    marginVertical: spacing.sm,
    borderRadius: radii.lg,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.background,
    overflow: 'hidden',
  },
  banner: { width: '100%', aspectRatio: 16 / 9 },
  bannerFallback: { backgroundColor: colors.primarySoft },
  cardBody: { padding: spacing.md },
  tagRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  classTag: { color: colors.warning, fontWeight: '700', fontSize: 12 },
  mediumPill: {
    backgroundColor: colors.surface,
    borderColor: colors.border,
    borderWidth: 1,
    borderRadius: radii.sm,
    paddingHorizontal: spacing.sm,
    paddingVertical: 2,
  },
  mediumText: { fontSize: 11, fontWeight: '600', color: colors.ink },
  cardTitle: { fontSize: 16, fontWeight: '800', color: colors.ink, marginTop: spacing.xs },
  cardMeta: { fontSize: 12, color: colors.muted, marginTop: spacing.xs },
  priceRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginTop: spacing.md },
  inlineRow: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm },
  salePrice: { fontSize: 20, fontWeight: '800', color: colors.ink },
  mrpPrice: { fontSize: 12, color: colors.muted, textDecorationLine: 'line-through' },
  offBadge: { color: colors.success, fontSize: 12, fontWeight: '800' },
  buyBtn: {
    backgroundColor: colors.primary,
    borderRadius: radii.md,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.sm + 2,
  },
  buyBtnText: { color: colors.onPrimary, fontWeight: '700', fontSize: 14 },
  emptyBox: { alignItems: 'center', padding: spacing.xl, gap: spacing.sm },
  emptyTitle: { fontSize: 16, fontWeight: '700', color: colors.ink },
  emptySub: { fontSize: 13, color: colors.muted, textAlign: 'center' },
});
