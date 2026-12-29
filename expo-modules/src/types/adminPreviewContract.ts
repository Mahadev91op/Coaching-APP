import type {
  DrillSheetType,
  GoalCardItem,
  GoalCatalogDocument,
  GoalDrillNode,
  GoalFeaturesConfig,
  PastelBadgeToken,
} from './goalCatalog';

export type AdminPreviewScreen = 'login' | 'otp' | 'name' | 'select_goal' | 'drill_sheet';

export interface AdminCatalogDraftState {
  catalog: GoalCatalogDocument;
  activePreviewScreen: AdminPreviewScreen;
  activeDrillSheetType: DrillSheetType | null;
  previewLanguage: 'en' | 'hi';
  isDirty: boolean;
}

export interface AdminCatalogActions {
  togglePopularPin: (itemId: string) => void;
  reorderSection: (
    section: 'popularExams' | 'allExams' | 'otherOfferings',
    orderedIds: string[],
  ) => void;
  toggleItemEnabled: (
    section: 'popularExams' | 'allExams' | 'otherOfferings',
    itemId: string,
  ) => void;
  updateItemBadgeToken: (
    section: 'popularExams' | 'allExams' | 'otherOfferings',
    itemId: string,
    token: PastelBadgeToken,
  ) => void;
  upsertDrillNode: (node: GoalDrillNode) => void;
  toggleDrillNodeEnabled: (nodeId: string) => void;
  updateFeatures: (patch: Partial<GoalFeaturesConfig>) => void;
  publishToFirestore: () => Promise<void>;
}

/**
 * Contract used by the Admin Web Panel side-by-side live mobile preview.
 */
export interface AdminPreviewPostMessage {
  source: 'devsamacademy-admin';
  type: 'GOAL_CATALOG_DRAFT_UPDATED';
  payload: AdminCatalogDraftState;
}

export function clampPopularExams(
  items: GoalCardItem[],
  limit = 4,
): GoalCardItem[] {
  return [...items]
    .filter((i) => i.isEnabled)
    .sort((a, b) => a.sortOrder - b.sortOrder)
    .slice(0, Math.min(Math.max(limit, 1), 4));
}
