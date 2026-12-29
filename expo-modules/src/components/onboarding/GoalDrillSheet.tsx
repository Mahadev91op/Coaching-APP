import React from 'react';
import { FlatList, Modal, Pressable, StyleSheet, Text, View } from 'react-native';
import { ArrowLeft, ChevronRight, Award, MapPin } from 'lucide-react-native';
import { useTheme } from '../../context/ThemeContext';
import type { GoalDrillNode } from '../../types/goalCatalog';

interface GoalDrillSheetProps {
  visible: boolean;
  title: string;
  breadcrumb: string;
  nodes: GoalDrillNode[];
  onBack: () => void;
  onSelect: (node: GoalDrillNode) => void;
  onClose: () => void;
}

export function GoalDrillSheet({
  visible,
  title,
  breadcrumb,
  nodes,
  onBack,
  onSelect,
  onClose,
}: GoalDrillSheetProps) {
  const { colors } = useTheme();

  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose}>
      <Pressable style={[styles.backdrop, { backgroundColor: colors.scrim }]} onPress={onClose}>
        <Pressable
          style={[styles.sheet, { backgroundColor: colors.background, borderColor: colors.border }]}
          onPress={() => undefined}
        >
          <View style={styles.header}>
            <Pressable style={styles.backBtn} onPress={onBack} accessibilityLabel="Go back">
              <ArrowLeft size={20} color={colors.textPrimary} strokeWidth={1.75} />
            </Pressable>
            <View style={{ flex: 1 }}>
              <Text style={[styles.title, { color: colors.textPrimary }]}>{title}</Text>
              {!!breadcrumb && (
                <Text style={[styles.subtitle, { color: colors.textSecondary }]} numberOfLines={1}>
                  {breadcrumb}
                </Text>
              )}
            </View>
          </View>

          <FlatList
            data={nodes}
            keyExtractor={(item) => item.id}
            style={styles.list}
            contentContainerStyle={{ gap: 10, paddingBottom: 16 }}
            renderItem={({ item }) => {
              const pastel = colors.pastel[item.badgeToken];
              const isStateMap = item.iconKey === 'state_map';
              return (
                <Pressable
                  style={[styles.row, { backgroundColor: colors.background, borderColor: colors.border }]}
                  onPress={() => onSelect(item)}
                >
                  <View style={[styles.iconBox, { backgroundColor: pastel.bg }]}>
                    {isStateMap ? (
                      <MapPin size={18} color={colors.pastel.butter.fg} strokeWidth={1.9} />
                    ) : (
                      <Award size={18} color={pastel.fg} strokeWidth={1.9} />
                    )}
                  </View>
                  <Text style={[styles.rowLabel, { color: colors.textPrimary }]} numberOfLines={2}>
                    {item.title}
                  </Text>
                  {!item.isLeaf && item.nextSheetType ? (
                    <ChevronRight size={18} color={colors.textSecondary} strokeWidth={1.75} />
                  ) : null}
                </Pressable>
              );
            }}
          />
        </Pressable>
      </Pressable>
    </Modal>
  );
}

const styles = StyleSheet.create({
  backdrop: { flex: 1, justifyContent: 'flex-end' },
  sheet: { borderTopLeftRadius: 24, borderTopRightRadius: 24, borderWidth: 1, padding: 20, maxHeight: '78%' },
  header: { flexDirection: 'row', alignItems: 'center', gap: 10, marginBottom: 14 },
  backBtn: { width: 48, height: 48, borderRadius: 24, alignItems: 'center', justifyContent: 'center' },
  title: { fontSize: 19, fontWeight: '700' },
  subtitle: { fontSize: 12, marginTop: 2 },
  list: { flexGrow: 0 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, borderWidth: 1, borderRadius: 14, padding: 12, minHeight: 56 },
  iconBox: { width: 40, height: 40, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  rowLabel: { flex: 1, fontSize: 15, fontWeight: '600' },
});
