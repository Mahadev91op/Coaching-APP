import type { GoalCatalogDocument } from '../types/goalCatalog';

/**
 * Offline fallback only — used when Firestore `goal_catalog/main` is unreachable or not yet seeded.
 * Mirrors `/firestore/seed_goal_catalog_main.json`.
 */
export const MOCK_GOAL_CATALOG: GoalCatalogDocument = {
  schemaVersion: 1,
  updatedAt: '2026-12-28T04:15:00Z',
  featuresConfig: {
    enableLocationPrompt: true,
    enableNotificationPrompt: true,
    enableTruecallerSheet: true,
    popularExamLimit: 4,
    defaultCountryIso: 'IN',
    defaultDialCode: '+91',
  },
  popularExams: [
    { id: 'iit_jee', title: 'IIT-JEE', subtitle: 'JEE Main & Advanced', shortLabel: 'IIT-JEE', categoryGroup: 'JEE/NEET', badgeToken: 'sky', iconKey: 'atom', isEnabled: true, sortOrder: 1, childSheetType: null },
    { id: 'neet', title: 'NEET', subtitle: 'UG Medical Entrance', shortLabel: 'NEET', categoryGroup: 'JEE/NEET', badgeToken: 'mint', iconKey: 'microscope', isEnabled: true, sortOrder: 2, childSheetType: null },
    { id: 'upsc', title: 'UPSC', subtitle: 'CSE & State PCS', shortLabel: 'UPSC', categoryGroup: 'College', badgeToken: 'cream', iconKey: 'landmark', isEnabled: true, sortOrder: 3, childSheetType: null },
    { id: 'govt_exams', title: 'Govt. Exams', subtitle: 'SSC, Railways & Banking', shortLabel: 'Govt. Exams', categoryGroup: 'College', badgeToken: 'rose', iconKey: 'medal', isEnabled: true, sortOrder: 4, childSheetType: null },
  ],
  allExams: [
    { id: 'eng_med_college', title: 'Engineering & Medical Exams (College & Job)', subtitle: 'GATE, ESE, NEET PG and others', shortLabel: 'GATE / PG', categoryGroup: 'College', badgeToken: 'sky', iconKey: 'atom', infoText: 'Includes GATE, ESE, NEET PG, and postgraduate prep.', isEnabled: true, sortOrder: 1, childSheetType: null },
    { id: 'college_entrance', title: 'College Entrance Exams (UG & PG)', subtitle: 'CAT, CLAT, CUET and 8 others', shortLabel: 'College Entrance', categoryGroup: 'College', badgeToken: 'lavender', iconKey: 'checklist', infoText: 'Covers CUET, CAT, CLAT, IPMAT, and design entrances.', isEnabled: true, sortOrder: 2, childSheetType: null },
    { id: 'schools_boards', title: 'Schools, Boards & Olympiads', subtitle: 'Class 1st to 12th, CBSE, ICSE & State Boards', shortLabel: 'Schools', categoryGroup: 'Class 12', badgeToken: 'mint', iconKey: 'laurel', isEnabled: true, sortOrder: 3, childSheetType: 'exam' },
    { id: 'ca_cs_finance', title: 'CA, CS, Banking & Finance Courses', subtitle: 'Foundation, Inter & Final prep', shortLabel: 'CA & Finance', categoryGroup: 'College', badgeToken: 'amber', iconKey: 'calculator', isEnabled: true, sortOrder: 4, childSheetType: null },
    { id: 'all_govt_jobs', title: 'All Government Job Exams', subtitle: 'SSC CGL, CHSL, Railways, Defence & State PSC', shortLabel: 'Govt. Jobs', categoryGroup: 'College', badgeToken: 'rose', iconKey: 'building', isEnabled: true, sortOrder: 5, childSheetType: null },
    { id: 'net_teaching', title: 'NET Exams & Teacher Training', subtitle: 'UGC NET, CSIR NET, CTET & State TET', shortLabel: 'NET & TET', categoryGroup: 'College', badgeToken: 'teal', iconKey: 'cap', isEnabled: true, sortOrder: 6, childSheetType: null },
    { id: 'semester_prep', title: 'Semester Prep', subtitle: 'B.Tech, B.Sc, B.Com & BA University Notes', shortLabel: 'Semester', categoryGroup: 'College', badgeToken: 'cream', iconKey: 'campus', isEnabled: true, sortOrder: 7, childSheetType: null },
  ],
  otherOfferings: [
    { id: 'spoken_english', title: 'Earners - Spoken English', subtitle: 'Fluency, interview & communication practice', shortLabel: 'Spoken English', categoryGroup: 'College', badgeToken: 'lavender', iconKey: 'chat', isEnabled: true, sortOrder: 1 },
    { id: 'skills_career', title: 'Skills (Intern / Job Assistance)', subtitle: 'Coding, analytics, design & placement tracks', shortLabel: 'Skills', categoryGroup: 'College', badgeToken: 'sky', iconKey: 'briefcase', isEnabled: true, sortOrder: 2 },
    { id: 'online_degree', title: 'Online Degree', subtitle: 'UGC-approved flexible undergraduate programs', shortLabel: 'Online Degree', categoryGroup: 'College', badgeToken: 'cream', iconKey: 'laptop', isEnabled: true, sortOrder: 3 },
    { id: 'short_courses', title: 'DevSam Academy Express (Short Courses)', subtitle: 'Weekend crash revisions & workshops', shortLabel: 'Short Courses', categoryGroup: 'All', badgeToken: 'rose', iconKey: 'bolt', isEnabled: true, sortOrder: 4 },
    { id: 'gd_talk', title: 'DevSam Academy Talk', subtitle: 'Mentor Q&A and live peer discussions', shortLabel: 'DevSam Talk', categoryGroup: 'All', badgeToken: 'lavender', iconKey: 'forum', isEnabled: true, sortOrder: 5 },
    { id: 'gd_college', title: 'DevSam Academy Institute (College)', subtitle: 'Hands-on engineering & applied AI campus track', shortLabel: 'DevSam Institute', categoryGroup: 'College', badgeToken: 'amber', iconKey: 'campus', isEnabled: true, sortOrder: 6 },
  ],
  drillNodes: [
    { id: 'exam_class_9_12', parentId: 'schools_boards', sheetType: 'exam', title: 'Class 9th to 12', shortLabel: '9th–12th', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: 'class', isLeaf: false, isEnabled: true, sortOrder: 1 },
    { id: 'exam_class_1_8', parentId: 'schools_boards', sheetType: 'exam', title: 'Class 1st to 8th', shortLabel: '1st–8th', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: null, isLeaf: true, categoryGroup: 'Class 11', isEnabled: true, sortOrder: 2 },
    { id: 'exam_nios', parentId: 'schools_boards', sheetType: 'exam', title: 'NIOS', shortLabel: 'NIOS', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: null, isLeaf: true, categoryGroup: 'Class 12', isEnabled: true, sortOrder: 3 },
    { id: 'exam_olympiads', parentId: 'schools_boards', sheetType: 'exam', title: 'Olympiads', shortLabel: 'Olympiads', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: null, isLeaf: true, categoryGroup: 'JEE/NEET', isEnabled: true, sortOrder: 4 },
    { id: 'exam_curriculum', parentId: 'schools_boards', sheetType: 'exam', title: 'Curriculum (DevSam Academy Books)', shortLabel: 'Curriculum', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: null, isLeaf: true, categoryGroup: 'Class 12', isEnabled: true, sortOrder: 5 },
    { id: 'exam_international', parentId: 'schools_boards', sheetType: 'exam', title: 'International Boards', shortLabel: 'Intl. Boards', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: null, isLeaf: true, categoryGroup: 'Class 12', isEnabled: true, sortOrder: 6 },
    { id: 'class_9', parentId: 'exam_class_9_12', sheetType: 'class', title: 'Class 9', shortLabel: '9th', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: 'board', isLeaf: false, categoryGroup: 'Class 11', isEnabled: true, sortOrder: 1 },
    { id: 'class_10', parentId: 'exam_class_9_12', sheetType: 'class', title: 'Class 10', shortLabel: '10th', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: 'board', isLeaf: false, categoryGroup: 'Class 11', isEnabled: true, sortOrder: 2 },
    { id: 'class_11', parentId: 'exam_class_9_12', sheetType: 'class', title: 'Class 11', shortLabel: '11th', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: 'stream', isLeaf: false, categoryGroup: 'Class 11', isEnabled: true, sortOrder: 3 },
    { id: 'class_12', parentId: 'exam_class_9_12', sheetType: 'class', title: 'Class 12', shortLabel: '12th', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: 'stream', isLeaf: false, categoryGroup: 'Class 12', isEnabled: true, sortOrder: 4 },
    { id: 'stream_science', parentId: 'class_11', sheetType: 'stream', title: 'Science', shortLabel: 'Science', badgeToken: 'sky', iconKey: 'atom', nextSheetType: 'board', isLeaf: false, isEnabled: true, sortOrder: 1 },
    { id: 'stream_commerce', parentId: 'class_11', sheetType: 'stream', title: 'Commerce', shortLabel: 'Commerce', badgeToken: 'cream', iconKey: 'calculator', nextSheetType: 'board', isLeaf: false, isEnabled: true, sortOrder: 2 },
    { id: 'stream_arts', parentId: 'class_11', sheetType: 'stream', title: 'Arts', shortLabel: 'Arts', badgeToken: 'rose', iconKey: 'palette', nextSheetType: 'board', isLeaf: false, isEnabled: true, sortOrder: 3 },
    { id: 'board_cbse', parentId: 'any_stream', sheetType: 'board', title: 'CBSE', shortLabel: 'CBSE', badgeToken: 'mint', iconKey: 'laurel', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 1 },
    { id: 'board_icse', parentId: 'any_stream', sheetType: 'board', title: 'ICSE', shortLabel: 'ICSE', badgeToken: 'sky', iconKey: 'laurel', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 2 },
    { id: 'board_state', parentId: 'any_stream', sheetType: 'board', title: 'State Boards', shortLabel: 'State Boards', badgeToken: 'lavender', iconKey: 'map', nextSheetType: 'state_board', isLeaf: false, isEnabled: true, sortOrder: 3 },
    { id: 'state_up', parentId: 'board_state', sheetType: 'state_board', title: 'UP Board', shortLabel: 'UP Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 1 },
    { id: 'state_bihar', parentId: 'board_state', sheetType: 'state_board', title: 'Bihar Board', shortLabel: 'Bihar Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 2 },
    { id: 'state_mp', parentId: 'board_state', sheetType: 'state_board', title: 'MP State Board', shortLabel: 'MP Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 3 },
    { id: 'state_rajasthan', parentId: 'board_state', sheetType: 'state_board', title: 'Rajasthan State Board', shortLabel: 'Rajasthan Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 4 },
    { id: 'state_wb', parentId: 'board_state', sheetType: 'state_board', title: 'West Bengal Board', shortLabel: 'WB Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 5 },
    { id: 'state_assam', parentId: 'board_state', sheetType: 'state_board', title: 'Assam Board', shortLabel: 'Assam Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 6 },
    { id: 'state_jharkhand', parentId: 'board_state', sheetType: 'state_board', title: 'Jharkhand State Board', shortLabel: 'Jharkhand Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 7 },
    { id: 'state_jk', parentId: 'board_state', sheetType: 'state_board', title: 'J&K Board', shortLabel: 'J&K Board', badgeToken: 'lavender', iconKey: 'state_map', nextSheetType: null, isLeaf: true, isEnabled: true, sortOrder: 8 },
  ],
};
