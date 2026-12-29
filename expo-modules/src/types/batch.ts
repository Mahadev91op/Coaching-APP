export interface VideoAttachment {
  title: string;
  url: string;
  type: 'pdf' | 'dpp' | 'notes';
  sizeLabel?: string;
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
  youtubeId?: string;
  thumbnailUrl?: string;
  channelName?: string;
  description?: string;
  attachments?: VideoAttachment[];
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
  bannerKey?: string;
  accentToken?: string;
  termsSummary?: string;
  mrpInr: number;
  salePriceInr: number;
  offerBannerText?: string;
  highlights: string[];
  demoVideos: BatchDemoVideo[];
  teachers: BatchTeacher[];
  tests: BatchTestItem[];
  otherDetails?: BatchOtherDetail[];
  faqs: BatchFaq[];
  isEnabled: boolean;
}

export interface BatchChapterItem {
  id: string;
  title: string;
  lectureCount: number;
  pdfCount: number;
  videoUrl?: string;
  pdfUrl?: string;
}

export interface BatchSubjectFolder {
  id: string;
  batchId: string;
  subjectName: string;
  iconKey: string;
  chapterCount: number;
  chapters: BatchChapterItem[];
}

export interface AnnouncementItem {
  id: string;
  batchId: string;
  authorName: string;
  message: string;
  liveLink?: string;
  bannerUrl?: string;
  postedLabel: string;
}

export interface CouponItem {
  code: string;
  discountPercent: number;
  flatDiscountInr: number;
  minOrderInr: number;
  isActive: boolean;
  description: string;
}

export interface PaymentConfig {
  upiId: string;
  merchantName: string;
  whatsappNumber: string;
  supportPhone: string;
  timerSeconds: number;
  enabledMethods: string[];
}

export interface OrderSubmissionResult {
  orderId: string;
  orderCode: string;
  status: 'PENDING_VERIFICATION';
  finalAmountInr: number;
  utrNumber: string;
}
