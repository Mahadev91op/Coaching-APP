import React, { useEffect, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Image,
  Linking,
  Pressable,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { fetchAnnouncements } from '../../src/services/batchService';
import { colors, radii, spacing } from '../../src/theme/tokens';
import { AnnouncementItem } from '../../src/types/batch';

export default function AnnouncementsScreen() {
  const { batchId } = useLocalSearchParams<{ batchId?: string }>();
  const [items, setItems] = useState<AnnouncementItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchAnnouncements(batchId).then((data) => {
      setItems(data);
      setLoading(false);
    });
  }, [batchId]);

  return (
    <View style={styles.root}>
      <View style={styles.header}>
        <Pressable onPress={() => router.back()} style={styles.iconBtn}>
          <Ionicons name="arrow-back" size={22} color={colors.ink} />
        </Pressable>
        <Text style={styles.title}>Announcements</Text>
      </View>
      <FlatList
        data={items}
        keyExtractor={(item) => item.id}
        contentContainerStyle={styles.list}
        ListEmptyComponent={
          loading ? (
            <ActivityIndicator size="large" color={colors.primary} style={{ marginTop: 40 }} />
          ) : (
            <Text style={styles.empty}>No announcements yet.</Text>
          )
        }
        renderItem={({ item }) => (
          <View style={styles.card}>
            <Text style={styles.author}>{item.authorName}</Text>
            <Text style={styles.time}>{item.postedLabel}</Text>
            <Text style={styles.msg}>{item.message}</Text>
            {item.liveLink ? (
              <Pressable onPress={() => Linking.openURL(item.liveLink!)} style={styles.liveBtn}>
                <Text style={styles.liveText}>Watch Live / Open Link</Text>
              </Pressable>
            ) : null}
            {item.bannerUrl ? <Image source={{ uri: item.bannerUrl }} style={styles.banner} resizeMode="cover" /> : null}
          </View>
        )}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  header: { flexDirection: 'row', alignItems: 'center', borderBottomWidth: 1, borderBottomColor: colors.border, padding: spacing.xs },
  iconBtn: { width: 48, height: 48, alignItems: 'center', justifyContent: 'center' },
  title: { fontSize: 18, fontWeight: '800', color: colors.ink },
  list: { padding: spacing.lg, gap: spacing.md },
  empty: { textAlign: 'center', color: colors.muted, marginTop: spacing.xl },
  card: { borderWidth: 1, borderColor: colors.border, borderRadius: radii.lg, padding: spacing.md, gap: spacing.xs },
  author: { fontWeight: '700', color: colors.ink, fontSize: 15 },
  time: { color: colors.muted, fontSize: 12 },
  msg: { color: colors.ink, fontSize: 14, marginTop: spacing.xs },
  liveBtn: { alignSelf: 'flex-start', backgroundColor: colors.dangerSoft, paddingHorizontal: spacing.md, paddingVertical: spacing.sm, borderRadius: radii.sm, marginTop: spacing.xs },
  liveText: { color: colors.danger, fontWeight: '700', fontSize: 12 },
  banner: { width: '100%', height: 160, borderRadius: radii.md, marginTop: spacing.sm },
});
