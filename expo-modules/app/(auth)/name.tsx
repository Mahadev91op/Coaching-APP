import React, { useState } from 'react';
import { Pressable, SafeAreaView, StyleSheet, Text, TextInput, View } from 'react-native';
import { router } from 'expo-router';
import { useTheme } from '../../src/context/ThemeContext';
import { clientBrandConfig } from '../../src/config/themeConfig';

export default function EnterNameScreen() {
  const { colors } = useTheme();
  const [name, setName] = useState('');
  const valid = name.trim().length >= 2;

  return (
    <SafeAreaView style={[styles.root, { backgroundColor: colors.background }]}>
      <View style={styles.content}>
        <View style={styles.top}>
          <Text style={[styles.heading, { color: colors.textPrimary }]}>What should we call you?</Text>
          <Text style={[styles.subtitle, { color: colors.textSecondary }]}>
            This personalizes your {clientBrandConfig.name} classroom and revision notes.
          </Text>
          <TextInput
            value={name}
            onChangeText={setName}
            placeholder="Enter your full name"
            placeholderTextColor={colors.textSecondary}
            autoCapitalize="words"
            returnKeyType="done"
            onSubmitEditing={() => valid && router.replace('/(onboarding)/select-goal')}
            style={[styles.input, { borderColor: colors.primary, color: colors.textPrimary }]}
          />
        </View>

        <Pressable
          style={[styles.cta, { backgroundColor: valid ? colors.primary : colors.border }]}
          disabled={!valid}
          onPress={() => router.replace('/(onboarding)/select-goal')}
        >
          <Text style={[styles.ctaText, { color: colors.onPrimary }]}>Continue</Text>
        </Pressable>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  content: { flex: 1, justifyContent: 'space-between', padding: 24 },
  top: { gap: 14, paddingTop: 32 },
  heading: { fontSize: 28, fontWeight: '800' },
  subtitle: { fontSize: 14, lineHeight: 20 },
  input: { borderWidth: 1.6, borderRadius: 14, paddingHorizontal: 14, minHeight: 54, fontSize: 16 },
  cta: { minHeight: 52, borderRadius: 12, alignItems: 'center', justifyContent: 'center' },
  ctaText: { fontSize: 15, fontWeight: '700' },
});
