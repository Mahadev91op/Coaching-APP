export type PastelBadgeToken =
  | 'sky'
  | 'mint'
  | 'lemon'
  | 'cream'
  | 'amber'
  | 'rose'
  | 'lavender'
  | 'butter'
  | 'teal';

export type DrillSheetType = 'exam' | 'class' | 'stream' | 'board' | 'state_board';

export interface GoalFeaturesConfig {
  enableLocationPrompt: boolean;
  enableNotificationPrompt: boolean;
  enableTruecallerSheet: boolean;
  popularExamLimit: number;
  defaultCountryIso: string;
  defaultDialCode: string;
}

export interface GoalCardItem {
  id: string;
  title: string;
  subtitle: string;
  shortLabel: string;
  categoryGroup: 'All' | 'Class 11' | 'Class 12' | 'JEE/NEET' | 'College';
  badgeToken: PastelBadgeToken;
  iconKey: string;
  infoText?: string | null;
  isEnabled: boolean;
  sortOrder: number;
  childSheetType?: DrillSheetType | null;
}

export interface GoalDrillNode {
  id: string;
  parentId: string;
  sheetType: DrillSheetType;
  title: string;
  shortLabel: string;
  badgeToken: PastelBadgeToken;
  iconKey: string;
  nextSheetType?: DrillSheetType | null;
  isLeaf: boolean;
  categoryGroup?: 'All' | 'Class 11' | 'Class 12' | 'JEE/NEET' | 'College' | null;
  isEnabled: boolean;
  sortOrder: number;
}

export interface GoalCatalogDocument {
  schemaVersion: number;
  updatedAt: string;
  featuresConfig: GoalFeaturesConfig;
  popularExams: GoalCardItem[];
  allExams: GoalCardItem[];
  otherOfferings: GoalCardItem[];
  drillNodes: GoalDrillNode[];
}

export interface SelectedGoalPayload {
  pathIds: string[];
  formattedLabel: string;
  categoryGroup: GoalCardItem['categoryGroup'];
}
