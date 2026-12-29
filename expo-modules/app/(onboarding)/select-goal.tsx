import React, { useMemo, useState } from 'react';
import {
  Pressable,
  SafeAreaView,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { router } from 'expo-router';
import { Award, ChevronRight, Search } from 'lucide-react-native';
import { useTheme } from '../../src/context/ThemeContext';
import { MOCK_GOAL_CATALOG } from '../../src/data/mockGoalCatalog';
import { GoalDrillSheet } from '../../src/components/onboarding/GoalDrillSheet';
import type {
  DrillSheetType,
  GoalCardItem,
  GoalCatalogDocument,
  GoalDrillNode,
} from '../../src/types/goalCatalog';

interface DrillFrame {
  sheetType: DrillSheetType;
  parentId: string;
  title: string;
  breadcrumb: string;
}

const SHEET_TITLES: Record<DrillSheetType, string> = {
  exam: 'Select your Exam',
  class: 'Select your Class',
  stream: 'Select your Stream',
  board: 'Select your board',
  state_board: 'State Boards',
};

export default function SelectGoalScreen({
  catalog = MOCK_GOAL_CATALOG,
}: {
  catalog?: GoalCatalogDocument;
}) {
  const { colors } = useTheme();
  const [query, setQuery] = useState('');
  const [stack, setStack] = useState<DrillFrame[]>([]);
  const [labels, setLabels] = useState<string[]>([]);

  const q = query.trim().toLowerCase();
  const popular = useMemo(
    () =>
      catalog.popularExams
        .filter((i) => i.isEnabled && (!q || i.title.toLowerCase().includes(q)))
        .sort((a, b) => a.sortOrder - b.sortOrder)
        .slice(0, Math.min(catalog.featuresConfig.popularExamLimit, 4)),
    [catalog, q],
  );
  const allExams = useMemo(
    () =>
      catalog.allExams
        .filter((i) => i.isEnabled && (!q || i.title.toLowerCase().includes(q)))
        .sort((a, b) => a.sortOrder - b.sortOrder),
    [catalog, q],
  );
  const offerings = useMemo(
    () =>
      catalog.otherOfferings
        .filter((i) => i.isEnabled && (!q || i.title.toLowerCase().includes(q)))
        .sort((a, b) => a.sortOrder - b.sortOrder),
    [catalog, q],
  );

  const openTopItem = (item: GoalCardItem) => {
    if (item.childSheetType) {
      setLabels([]);
      setStack([
        {
          sheetType: item.childSheetType,
          parentId: item.id,
          title: SHEET_TITLES[item.childSheetType],
          breadcrumb: item.title,
        },
      ]);
      return;
    }
    router.replace({ pathname: '/(tabs)', params: { goalLabel: item.shortLabel } });
  };

  const activeFrame = stack[stack.length - 1];
  const activeNodes = useMemo(() => {
    if (!activeFrame) return [];
    const enabled = catalog.drillNodes.filter(
      (n) => n.isEnabled && n.sheetType === activeFrame.sheetType,
    );
    const exact = enabled.filter((n) => n.parentId === activeFrame.parentId);
    if (exact.length > 0) return exact.sort((a, b) => a.sortOrder - b.sortOrder);
    const fallbackParent =
      activeFrame.sheetType === 'stream'
        ? 'class_11'
        : activeFrame.sheetType === 'board'
          ? 'any_stream'
          : '';
    return enabled
      .filter((n) => n.parentId === fallbackParent)
      .sort((a, b) => a.sortOrder - b.sortOrder);
  }, [catalog, activeFrame]);

  const selectDrillNode = (node: GoalDrillNode) => {
    const nextLabels =
      node.sheetType === 'exam' ? labels : [...labels, node.shortLabel || node.title];
    if (!node.isLeaf && node.nextSheetType) {
      setLabels(nextLabels);
      setStack((prev) => [
        ...prev,
        {
          sheetType: node.nextSheetType as DrillSheetType,
          parentId: node.id,
          title: SHEET_TITLES[node.nextSheetType as DrillSheetType],
          breadcrumb: node.title,
        },
      ]);
    } else {
      setStack([]);
      router.replace({
        pathname: '/(tabs)',
        params: { goalLabel: nextLabels.join(' - ') || node.shortLabel },
      });
    }
  };

  return (
    <SafeAreaView style={[styles.root, { backgroundColor: colors.background }]}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <Text style={[styles.heading, { color: colors.textPrimary }]}>Select Your Goal</Text>
        <View style={[styles.searchBox, { borderColor: colors.border, backgroundColor: colors.background }]}>
          <Search size={18} color={colors.textSecondary} />
          <TextInput
            value={query}
            onChangeText={setQuery}
            placeholder="Search For Exams"
            placeholderTextColor={colors.textSecondary}
            style={[styles.searchInput, { color: colors.textPrimary }]}
          />
        </View>

        <Text style={[styles.sectionTitle, { color: colors.textPrimary }]}>Popular Exams</Text>
        <View style={styles.grid}>
          {popular.map((exam) => {
            const pastel = colors.pastel[exam.badgeToken];
            return (
              <Pressable
                key={exam.id}
                style={[styles.gridCard, { backgroundColor: pastel.bg }]}
                onPress={() => openTopItem(exam)}
              >
                <Award size={20} color={pastel.fg} strokeWidth={1.9} />
                <Text style={[styles.gridTitle, { color: colors.textPrimary }]} numberOfLines={2}>
                  {exam.title}
                </Text>
              </Pressable>
            );
          })}
        </View>

        <Text style={[styles.sectionTitle, { color: colors.textPrimary }]}>All Exams</Text>
        {allExams.map((item) => {
          const pastel = colors.pastel[item.badgeToken];
          return (
            <Pressable
              key={item.id}
              style={[styles.rowCard, { borderColor: colors.border, backgroundColor: colors.background }]}
              onPress={() => openTopItem(item)}
            >
              <View style={[styles.iconBox, { backgroundColor: pastel.bg }]}>
                <Award size={20} color={pastel.fg} strokeWidth={1.9} />
              </View>
              <View style={{ flex: 1 }}>
                <Text style={[styles.rowTitle, { color: colors.textPrimary }]}>{item.title}</Text>
                <Text style={[styles.rowSub, { color: colors.textSecondary }]} numberOfLines={1}>
                  {item.subtitle}
                </Text>
              </View>
              {item.childSheetType ? <ChevronRight size={18} color={colors.textSecondary} /> : null}
            </Pressable>
          );
        })}

        <Text style={[styles.sectionTitle, { color: colors.textPrimary }]}>Other Offerings</Text>
        {offerings.map((item) => {
          const pastel = colors.pastel[item.badgeToken];
          return (
            <Pressable
              key={item.id}
              style={[styles.rowCard, { borderColor: colors.border, backgroundColor: colors.background }]}
              onPress={() => openTopItem(item)}
            >
              <View style={[styles.iconBox, { backgroundColor: pastel.bg }]}>
                <Award size={20} color={pastel.fg} strokeWidth={1.9} />
              </View>
              <Text style={[styles.rowTitle, { color: colors.textPrimary, flex: 1 }]}>{item.title}</Text>
            </Pressable>
          );
        })}
      </ScrollView>

      <GoalDrillSheet
        visible={!!activeFrame}
        title={activeFrame?.title ?? ''}
        breadcrumb={activeFrame?.breadcrumb ?? ''}
        nodes={activeNodes}
        onBack={() => {
          setStack((prev) => prev.slice(0, -1));
          setLabels((prev) => (activeFrame?.sheetType === 'exam' ? prev : prev.slice(0, -1)));
        }}
        onSelect={selectDrillNode}
        onClose={() => {
          setStack([]);
          setLabels([]);
        }}
      />
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  scroll: { padding: 16, gap: 12, paddingBottom: 32 },
  heading: { fontSize: 22, fontWeight: '800' },
  searchBox: { flexDirection: 'row', alignItems: 'center', gap: 8, borderWidth: 1, borderRadius: 12, paddingHorizontal: 12, minHeight: 48 },
  searchInput: { flex: 1, fontSize: 15 },
  sectionTitle: { fontSize: 16, fontWeight: '700', marginTop: 6 },
  grid: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  gridCard: { width: '48%', flexDirection: 'row', alignItems: 'center', gap: 10, borderRadius: 14, padding: 14, minHeight: 66 },
  gridTitle: { flex: 1, fontSize: 14, fontWeight: '700' },
  rowCard: { flexDirection: 'row', alignItems: 'center', gap: 12, borderWidth: 1, borderRadius: 14, padding: 12, minHeight: 62 },
  iconBox: { width: 42, height: 42, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  rowTitle: { fontSize: 14, fontWeight: '700' },
  rowSub: { fontSize: 12, marginTop: 2 },
});
