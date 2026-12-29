/**
 * Synced Notes Store schema & auto-derived filter helpers for Expo Router modules.
 * Zero hardcoded mediums, subjects, groupings, or price ranges.
 */
export type NoteGroupType = 'Chapter-wise' | 'Syllabus-wise' | 'Others' | string;
export type NoteFileType = 'pdf' | 'image';

export interface StandaloneNote {
  id: string;
  title: string;
  subject: string;
  category: string;
  medium: string;
  groupType: NoteGroupType;
  fileType: NoteFileType;
  chapterTitle?: string;
  board?: string;
  authorName?: string;
  pageCount: number;
  rating: number;
  mrpInr: number;
  priceInr: number;
  coverKey?: string;
  coverUrl?: string;
  pdfUrl?: string;
  imageUrls?: string[];
  allowDownload: boolean;
  isEnabled: boolean;
}

export interface DerivedNoteFilters {
  groupings: string[];
  subjects: string[];
  mediums: string[];
}

export function deriveNoteFilters(notes: StandaloneNote[]): DerivedNoteFilters {
  const active = notes.filter((n) => n.isEnabled !== false);
  const preferredGroups = ['Chapter-wise', 'Syllabus-wise', 'Others'];
  const rawGroups = Array.from(new Set(active.map((n) => (n.groupType || 'Others').trim())));
  const orderedGroups = [
    ...preferredGroups.filter((g) => rawGroups.includes(g)),
    ...rawGroups.filter((g) => !preferredGroups.includes(g)).sort(),
  ];

  const subjects = Array.from(new Set(active.map((n) => n.subject.trim()).filter(Boolean))).sort();
  const mediums = Array.from(new Set(active.map((n) => n.medium.trim()).filter(Boolean))).sort();

  return {
    groupings: ['All', ...orderedGroups],
    subjects: ['All', ...subjects],
    mediums: ['All', ...mediums],
  };
}
