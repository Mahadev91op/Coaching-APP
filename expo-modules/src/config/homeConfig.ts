/**
 * Classic Astryx Home essentials configuration for Expo Router modules.
 * Synced strictly with Android HomeScreen.kt and DESIGN_RULES.md.
 */
export interface HomeQuickTileConfig {
  id: 'batches' | 'notes' | 'classes' | 'tests';
  title: string;
  subtitle: string;
  targetRoute: string;
}

export const homeMotion = {
  fastMs: 170,
  mediumMs: 320,
  pressedScale: 0.975,
} as const;

export const homeEssentialsConfig = {
  maxTopBatches: 4,
  bottomSafeClearance: 88,
  quickTiles: [
    {
      id: 'batches',
      title: 'Live Batches',
      subtitle: 'Classes & PDFs',
      targetRoute: '/(tabs)/batches',
    },
    {
      id: 'notes',
      title: 'Notes Store',
      subtitle: 'Handwritten',
      targetRoute: '/(tabs)/notes',
    },
    {
      id: 'classes',
      title: 'My Classes',
      subtitle: 'Saved & active',
      targetRoute: '/(tabs)/classes',
    },
    {
      id: 'tests',
      title: 'Test Series',
      subtitle: 'Mock & PYQs',
      targetRoute: '/(tabs)/batches',
    },
  ] as HomeQuickTileConfig[],
  heroSlides: [
    {
      id: 'hero_study',
      badge: 'LIVE BATCHES 2027',
      title: 'Clear concepts.\nScore your best.',
      subtitle: 'Structured live classes, crisp notes & weekly mock tests for your goal.',
      ctaLabel: 'Explore Batches',
    },
    {
      id: 'hero_focus',
      badge: 'FREE DEMO CLASSES',
      title: 'Study calm,\nstay consistent.',
      subtitle: 'Watch full teacher demos and syllabus breakdowns before enrolling.',
      ctaLabel: 'Watch Demos',
    },
  ],
} as const;
