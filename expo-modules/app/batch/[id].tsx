import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Linking,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import {
  fetchAnnouncements,
  fetchBatchById,
  fetchBatchChapters,
  fetchPaymentConfig,
} from '../../src/services/batchService';
import { colors, radii, spacing } from '../../src/theme/tokens';
import {
  AnnouncementItem,
  BatchItem,
  BatchSubjectFolder,
  PaymentConfig,
} from '../../src/types/batch';

const TABS = ['Description', 'All classes', 'Tests', 'Community'] as const;

export default function BatchDetailScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const [batch, setBatch] = useState<BatchItem | null>(null);
  const [folders, setFolders] = useState<BatchSubjectFolder[]>([]);
  const [announcements, setAnnouncements] = useState<AnnouncementItem[]>([]);
  const [paymentConfig, setPaymentConfig] = useState<PaymentConfig | null>(null);
  const [activeTab, setActiveTab] = useState<number>(0);
  const [expandedFaq, setExpandedFaq] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!id) return;
    let mounted = true;
    Promise.all([
      fetchBatchById(id),
      fetchBatchChapters(id),
      fetchAnnouncements(id),
      fetchPaymentConfig(),
    ]).then(([b, ch, ann, pay]) => {
      if (mounted) {
        setBatch(b);
        setFolders(ch);
        setAnnouncements(ann);
        setPaymentConfig(pay);
        setLoading(false);
      }
    });
    return () => {
      mounted = false;
    };
  }, [id]);

  if (loading) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={colors.primary} />
      </View>
    );
  }

  if (!batch) {
    return (
      <View style={styles.center}>
        <Text style={styles.title}>Batch not found</Text>
      </View>
    );
  }

  const pctOff =
    batch.mrpInr > batch.salePriceInr
      ? Math.round(((batch.mrpInr - batch.salePriceInr) / batch.mrpInr) * 100)
      : 0;

  return (
    <View style={styles.root}>
      {/* Header */}
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} style={styles.iconBtn}>
          <Ionicons name="arrow-back" size={22} color={colors.ink} />
        </Pressable>
        <Text numberOfLines={1} style={styles.headerTitle}>{batch.title}</Text>
        <Pressable
          onPress={() => {
            const num = (paymentConfig?.whatsappNumber ?? '').replace(/\D/g, '');
            if (num) Linking.openURL(`https://wa.me/${num}?text=${encodeURIComponent(`Help with ${batch.title}`)}`);
          }}
          style={styles.iconBtn}
        >
          <Ionicons name="logo-whatsapp" size={22} color={colors.success} />
        </Pressable>
        <Pressable onPress={() => router.push({ pathname: '/batch/announcements', params: { batchId: batch.id } })} style={styles.iconBtn}>
          <Ionicons name="notifications-outline" size={22} color={colors.ink} />
        </Pressable>
      </View>

      {/* Tabs */}
      <View style={styles.tabRow}>
        {TABS.map((label, idx) => (
          <Pressable key={label} style={[styles.tabItem, activeTab === idx && styles.tabActive]} onPress={() => setActiveTab(idx)}>
            <Text style={[styles.tabText, activeTab === idx && styles.tabTextActive]}>{label}</Text>
          </Pressable>
        ))}
      </View>

      <ScrollView contentContainerStyle={styles.scrollContent}>
        {activeTab === 0 ? (
          <View style={styles.sectionGap}>
            <View style={styles.highlightCard}>
              <Text style={styles.badgeText}>Regular • {batch.classTag} • {batch.medium}</Text>
              <Text style={styles.bodyText}>{batch.subtitle}</Text>
            </View>
            <View style={styles.card}>
              <Text style={styles.sectionHeading}>This Batch Includes</Text>
              <Text style={styles.metaText}>Duration: {batch.durationLabel}</Text>
              <Text style={styles.metaText}>Validity: {batch.validityLabel}</Text>
              <Text style={styles.metaText}>Support: {batch.supportContact || paymentConfig?.supportPhone}</Text>
              <Text style={styles.metaText}>Subjects: {batch.subjectsSummary}</Text>
              {(batch.highlights ?? []).map((h) => (
                <Text key={h} style={styles.checkText}>✓ {h}</Text>
              ))}
            </View>
            {batch.demoVideos.length > 0 ? (
              <View>
                <Text style={styles.sectionHeading}>Demo Videos</Text>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.hScroll}>
                  {batch.demoVideos.map((v) => (
                    <Pressable key={v.id} style={styles.demoCard} onPress={() => Linking.openURL(v.youtubeUrl)}>
                      <Ionicons name="play-circle" size={32} color={colors.primary} />
                      <Text style={styles.cardTitle} numberOfLines={2}>{v.title}</Text>
                      <Text style={styles.metaText}>{v.durationLabel}</Text>
                    </Pressable>
                  ))}
                </ScrollView>
              </View>
            ) : null}
            {batch.teachers.length > 0 ? (
              <View>
                <Text style={styles.sectionHeading}>Know Your Teachers</Text>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.hScroll}>
                  {batch.teachers.map((t) => (
                    <View key={t.id} style={styles.teacherCard}>
                      <View style={styles.avatar}>
                        <Text style={styles.avatarText}>{t.initials}</Text>
                      </View>
                      <Text style={styles.cardTitle}>{t.name}</Text>
                      <Text style={styles.teacherSub}>{t.subject}</Text>
                      <Text style={styles.metaText}>{t.experienceLabel}</Text>
                    </View>
                  ))}
                </ScrollView>
              </View>
            ) : null}
            {batch.faqs.length > 0 ? (
              <View style={styles.sectionGap}>
                <Text style={styles.sectionHeading}>FAQs</Text>
                {batch.faqs.map((faq, idx) => (
                  <Pressable key={faq.question} style={styles.card} onPress={() => setExpandedFaq(expandedFaq === idx ? null : idx)}>
                    <Text style={styles.cardTitle}>{faq.question}</Text>
                    {expandedFaq === idx ? <Text style={[styles.metaText, { marginTop: 6 }]}>{faq.answer}</Text> : null}
                  </Pressable>
                ))}
              </View>
            ) : null}
          </View>
        ) : null}

        {activeTab === 1 ? (
          <View style={styles.sectionGap}>
            {folders.map((folder) => (
              <View key={folder.id} style={styles.folderRow}>
                <View style={styles.folderBadge}>
                  <Ionicons name="folder-open-outline" size={20} color={colors.primary} />
                </View>
                <View style={{ flex: 1 }}>
                  <Text style={styles.cardTitle}>{folder.subjectName}</Text>
                  <Text style={styles.metaText}>{folder.chapterCount} Chapters</Text>
                </View>
                <Ionicons name="chevron-forward" size={18} color={colors.muted} />
              </View>
            ))}
          </View>
        ) : null}

        {activeTab === 2 ? (
          <View style={styles.sectionGap}>
            {(batch.tests ?? []).map((tst) => (
              <View key={tst.id} style={styles.folderRow}>
                <View style={{ flex: 1 }}>
                  <Text style={styles.cardTitle}>{tst.title}</Text>
                  <Text style={styles.metaText}>{tst.questionsCount} Qs • {tst.durationMinutes} mins • {tst.dateLabel}</Text>
                </View>
                <Text style={styles.offText}>{tst.isFree ? 'FREE' : 'BATCH'}</Text>
              </View>
            ))}
          </View>
        ) : null}

        {activeTab === 3 ? (
          <View style={styles.sectionGap}>
            {announcements.map((a) => (
              <View key={a.id} style={styles.card}>
                <Text style={styles.cardTitle}>{a.authorName} • {a.postedLabel}</Text>
                <Text style={[styles.bodyText, { marginTop: 6 }]}>{a.message}</Text>
                {a.liveLink ? (
                  <Pressable onPress={() => Linking.openURL(a.liveLink!)} style={styles.linkBtn}>
                    <Text style={styles.linkText}>Watch Live / Open Link</Text>
                  </Pressable>
                ) : null}
              </View>
            ))}
          </View>
        ) : null}
      </ScrollView>

      {/* Sticky Buy Bar */}
      <View style={styles.bottomBar}>
        <View>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: spacing.sm }}>
            <Text style={styles.priceBig}>₹{batch.salePriceInr}</Text>
            {batch.mrpInr > batch.salePriceInr ? <Text style={styles.mrp}>₹{batch.mrpInr}</Text> : null}
          </View>
          {pctOff > 0 ? <Text style={styles.offText}>{pctOff}% OFF</Text> : null}
        </View>
        <Pressable
          style={styles.buyBtn}
          onPress={() => router.push({ pathname: '/checkout/summary', params: { batchId: batch.id } })}
        >
          <Text style={styles.buyText}>BUY NOW</Text>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.background },
  title: { fontSize: 16, fontWeight: '700', color: colors.ink },
  header: { flexDirection: 'row', alignItems: 'center', paddingHorizontal: spacing.xs, paddingVertical: spacing.xs },
  iconBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  headerTitle: { flex: 1, fontSize: 16, fontWeight: '700', color: colors.ink },
  tabRow: { flexDirection: 'row', borderBottomWidth: 1, borderBottomColor: colors.border },
  tabItem: { flex: 1, alignItems: 'center', paddingVertical: spacing.md, borderBottomWidth: 3, borderBottomColor: 'transparent' },
  tabActive: { borderBottomColor: colors.primary },
  tabText: { fontSize: 12, fontWeight: '600', color: colors.muted },
  tabTextActive: { color: colors.primary, fontWeight: '800' },
  scrollContent: { padding: spacing.lg, paddingBottom: 100 },
  sectionGap: { gap: spacing.md },
  highlightCard: { backgroundColor: colors.primarySoft, borderRadius: radii.lg, padding: spacing.md, gap: spacing.xs },
  badgeText: { color: colors.primary, fontWeight: '800', fontSize: 12 },
  card: { borderWidth: 1, borderColor: colors.border, borderRadius: radii.lg, padding: spacing.md, backgroundColor: colors.background },
  sectionHeading: { fontSize: 16, fontWeight: '800', color: colors.ink, marginBottom: spacing.xs },
  bodyText: { fontSize: 14, color: colors.ink },
  metaText: { fontSize: 13, color: colors.muted, marginTop: 2 },
  checkText: { fontSize: 13, color: colors.success, fontWeight: '600', marginTop: 4 },
  hScroll: { gap: spacing.md, paddingVertical: spacing.xs },
  demoCard: { width: 200, borderWidth: 1, borderColor: colors.border, borderRadius: radii.md, padding: spacing.md, gap: spacing.xs },
  teacherCard: { width: 148, borderWidth: 1, borderColor: colors.border, borderRadius: radii.md, padding: spacing.md, alignItems: 'center', gap: 4 },
  avatar: { width: 52, height: 52, borderRadius: radii.pill, backgroundColor: colors.primarySoft, alignItems: 'center', justifyContent: 'center' },
  avatarText: { color: colors.primary, fontWeight: '800', fontSize: 16 },
  teacherSub: { color: colors.primary, fontSize: 12, fontWeight: '600' },
  cardTitle: { fontSize: 14, fontWeight: '700', color: colors.ink },
  folderRow: { flexDirection: 'row', alignItems: 'center', borderWidth: 1, borderColor: colors.border, borderRadius: radii.md, padding: spacing.md, gap: spacing.md },
  folderBadge: { width: 42, height: 42, borderRadius: radii.md, backgroundColor: colors.primarySoft, alignItems: 'center', justifyContent: 'center' },
  linkBtn: { marginTop: spacing.sm, backgroundColor: colors.dangerSoft, paddingHorizontal: spacing.md, paddingVertical: spacing.sm, borderRadius: radii.sm, alignSelf: 'flex-start' },
  linkText: { color: colors.danger, fontWeight: '700', fontSize: 12 },
  bottomBar: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', padding: spacing.lg, borderTopWidth: 1, borderTopColor: colors.border, backgroundColor: colors.background },
  priceBig: { fontSize: 22, fontWeight: '800', color: colors.ink },
  mrp: { fontSize: 13, color: colors.muted, textDecorationLine: 'line-through' },
  offText: { fontSize: 12, fontWeight: '800', color: colors.success },
  buyBtn: { backgroundColor: colors.primary, borderRadius: radii.md, paddingHorizontal: spacing.xl, paddingVertical: spacing.md },
  buyText: { color: colors.onPrimary, fontWeight: '800', fontSize: 14 },
});
