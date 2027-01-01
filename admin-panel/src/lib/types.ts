import type { Timestamp } from "firebase/firestore";

export type AdminModule =
  | "dashboard"
  | "batches"
  | "notes"
  | "courses"
  | "announcements"
  | "orders"
  | "coupons"
  | "goals"
  | "students"
  | "settings"
  | "admins";

export interface VideoAttachment {
  title: string;
  type: string;
  url: string;
}

export interface BatchOtherDetail {
  label: string;
  value: string;
}

export interface BatchDemoVideo {
  id: string;
  title: string;
  subject: string;
  durationLabel: string;
  youtubeUrl: string;
  youtubeId: string;
  thumbnailUrl: string;
  channelName: string;
  description: string;
  attachments: VideoAttachment[];
}

export interface BatchTeacher {
  id: string;
  name: string;
  subject: string;
  experienceLabel: string;
  initials: string;
}

export interface BatchTestItem {
  id: string;
  title: string;
  questionsCount: number;
  durationMinutes: number;
  isFree: boolean;
  dateLabel: string;
}

export interface BatchFaq {
  question: string;
  answer: string;
}

export interface BatchItem {
  id: string;
  title: string;
  subtitle: string;
  classTag: string;
  medium: string;
  board: string;
  goalTags: string[];
  startDateLabel: string;
  statusLabel: string;
  durationLabel: string;
  validityLabel: string;
  supportContact: string;
  subjectsSummary: string;
  bannerUrl: string;
  bannerKey: string;
  accentToken: string;
  termsSummary: string;
  mrpInr: number;
  salePriceInr: number;
  offerBannerText: string;
  highlights: string[];
  demoVideos: BatchDemoVideo[];
  teachers: BatchTeacher[];
  tests: BatchTestItem[];
  otherDetails: BatchOtherDetail[];
  faqs: BatchFaq[];
  isEnabled: boolean;
}

export interface LectureAttachment {
  title: string;
  type: string;
  url: string;
  sizeLabel: string;
}

export interface SubjectNode {
  id: string;
  batchId: string;
  title: string;
  iconKey: string;
  orderIndex: number;
  chapterCount: number;
  lectureCount: number;
  pdfCount: number;
  latestUpdatedAtMillis: number;
}

export interface ChapterNode {
  id: string;
  subjectId: string;
  batchId: string;
  title: string;
  orderIndex: number;
  lectureCount: number;
  pdfCount: number;
  isNew: boolean;
  releasedAtMillis: number;
}

export interface LectureNode {
  id: string;
  chapterId: string;
  subjectId: string;
  subjectName: string;
  chapterTitle: string;
  batchId: string;
  title: string;
  description: string;
  teacherName: string;
  orderIndex: number;
  durationSeconds: number;
  youtubeId: string;
  youtubeUrl: string;
  thumbnailUrl: string;
  isLive: boolean;
  isFreePreview: boolean;
  releasedAtMillis: number;
  attachments: LectureAttachment[];
}

export interface LiveSessionNode {
  id: string;
  batchId: string;
  title: string;
  subjectName: string;
  teacherName: string;
  youtubeId: string;
  youtubeUrl: string;
  thumbnailUrl: string;
  status: "UPCOMING" | "LIVE" | "ENDED";
  scheduledStartMillis: number;
  isChatEnabled: boolean;
}

export interface TestPaper {
  id: string;
  batchId: string;
  title: string;
  subjectName: string;
  durationMinutes: number;
  totalQuestions: number;
  marksPerQuestion: number;
  negativeMarks: number;
  isFree: boolean;
  dateLabel: string;
  orderIndex: number;
}

export interface McqQuestion {
  id: string;
  orderIndex: number;
  questionEn: string;
  questionHi: string;
  optionsEn: string[];
  optionsHi: string[];
  correctIndex: number;
  explanationEn: string;
  explanationHi: string;
  subjectTag: string;
}

export interface NoteSamplePage {
  pageNumber: number;
  heading: string;
  body: string;
  keyPoints: string[];
  formulaBox: string;
}

export interface StandaloneNote {
  id: string;
  title: string;
  subject: string;
  category: string;
  medium: string;
  groupType: string;
  fileType: string;
  chapterTitle: string;
  board: string;
  authorName: string;
  pageCount: number;
  rating: number;
  mrpInr: number;
  priceInr: number;
  coverKey: string;
  coverUrl: string;
  pdfUrl: string;
  imageUrls: string[];
  allowDownload: boolean;
  isEnabled: boolean;
  samplePages: NoteSamplePage[];
}

export interface CourseItem {
  id: string;
  title: string;
  subtitle: string;
  category: string;
  medium: string;
  instructorName: string;
  instructorRole: string;
  rating: number;
  reviewCount: number;
  mrpInr: number;
  priceInr: number;
  durationLabel: string;
  highlights: string[];
  thumbnailKey: string;
  thumbnailUrl: string;
  sampleVideoId: string;
  featured: boolean;
  lessonCount: number;
}

export interface AnnouncementItem {
  id: string;
  batchId: string;
  authorName: string;
  title: string;
  message: string;
  category: string;
  priority: "NORMAL" | "HIGH" | "URGENT";
  isPinned: boolean;
  liveLink: string;
  ctaLabel: string;
  bannerUrl: string;
  postedLabel: string;
  targetAudience: string;
  createdAtMillis: number;
  expiresAtMillis: number;
  isActive: boolean;
}

export interface OrderRecord {
  id: string;
  userId: string;
  userName: string;
  userEmail: string;
  itemId: string;
  itemType: "COURSE" | "NOTE";
  itemTitle: string;
  mrpInr: number;
  salePriceInr: number;
  discountInr: number;
  finalAmountInr: number;
  couponCode?: string;
  orderCode: string;
  batchBannerUrl?: string;
  upiIdUsed?: string;
  paymentNote?: string;
  razorpayOrderId?: string;
  razorpayPaymentId?: string;
  paymentStatus?: string;
  paymentMethod: string;
  utrNumber: string;
  status: "PENDING_VERIFICATION" | "PAYMENT_PENDING" | "APPROVED" | "REJECTED";
  createdAt?: Timestamp | null;
}

export interface CouponItem {
  code: string;
  discountPercent: number;
  flatDiscountInr: number;
  minOrderInr: number;
  isActive: boolean;
  description: string;
}

export interface ReferralConfig {
  isEnabled: boolean;
  discountPercent: number;
  maxDiscountInr: number;
  minOrderInr: number;
  promoCode: string;
  headline: string;
  description: string;
  rewardNote: string;
}

export interface ReferralRecord {
  code: string;
  ownerUserId: string;
  ownerName: string;
  discountPercent: number;
  usageCount: number;
  createdAt?: Timestamp | null;
}

export interface PaymentConfig {
  upiId: string;
  merchantName: string;
  whatsappNumber: string;
  supportPhone: string;
  timerSeconds: number;
  enabledMethods: string[];
  razorpayKeyId: string;
  backendBaseUrl: string;
  razorpayEnabled: boolean;
}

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
  categoryGroup: string;
  badgeToken: string;
  iconKey: string;
  infoText?: string;
  isEnabled: boolean;
  sortOrder: number;
  childSheetType?: string;
}

export interface GoalDrillNode {
  id: string;
  parentId: string;
  sheetType: string;
  title: string;
  shortLabel: string;
  badgeToken: string;
  iconKey: string;
  nextSheetType?: string;
  isLeaf: boolean;
  categoryGroup?: string;
  isEnabled: boolean;
  sortOrder: number;
}

export interface GoalCatalog {
  schemaVersion: number;
  updatedAt: string;
  featuresConfig: GoalFeaturesConfig;
  popularExams: GoalCardItem[];
  allExams: GoalCardItem[];
  otherOfferings: GoalCardItem[];
  drillNodes: GoalDrillNode[];
}

export interface UserProfile {
  id: string;
  userId: string;
  displayName: string;
  email: string;
  photoUrl?: string | null;
  phoneE164?: string | null;
  preferredLanguage: string;
  selectedCategory: string;
  selectedGoalPath: string[];
  selectedGoalLabel?: string | null;
  notificationConsent: boolean;
  streakDays: number;
  lastActiveDateIst?: string | null;
  referralCode: string;
  referredByCode?: string | null;
  referralDiscountAvailable: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface EnrollmentRecord {
  id: string;
  itemId: string;
  itemType: "COURSE" | "NOTE";
  title: string;
  completedLessonIds: string[];
  completedDppIds: string[];
  lastLessonId?: string | null;
  progressPercent: number;
  quizScore?: number | null;
  enrolledAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface TestAttemptRecord {
  id: string;
  testId: string;
  batchId: string;
  testTitle: string;
  totalQuestions: number;
  answeredCount: number;
  correctCount: number;
  wrongCount: number;
  skippedCount: number;
  scoreMarks: number;
  maxMarks: number;
  percentScore: number;
  timeTakenSeconds: number;
  createdAt?: Timestamp | null;
}

export interface AdminUserRecord {
  email: string;
  displayName: string;
  role: "SUPER_ADMIN" | "EDITOR";
  isActive: boolean;
  addedBy?: string;
  addedAtMillis?: number;
}

export interface LegacyBatchChapterItem {
  id: string;
  title: string;
  subtitle?: string;
  type?: string;
  durationOrPages?: string;
  url?: string;
  isLocked?: boolean;
}

export interface LegacyBatchSubjectFolder {
  id: string;
  batchId: string;
  subjectName: string;
  iconKey: string;
  chapterCount: number;
  chapters: LegacyBatchChapterItem[];
}

