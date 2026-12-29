import {
  collection,
  doc,
  getDoc,
  getDocs,
  getFirestore,
  query,
  where,
} from 'firebase/firestore';
import {
  AnnouncementItem,
  BatchItem,
  BatchSubjectFolder,
  CouponItem,
  PaymentConfig,
} from '../types/batch';

const FALLBACK_PAYMENT_CONFIG: PaymentConfig = {
  upiId: 'devsamacademy@upi',
  merchantName: 'DevSam Academy',
  whatsappNumber: '+919876543210',
  supportPhone: '+91 98765 43210',
  timerSeconds: 600,
  enabledMethods: ['phonepe', 'gpay', 'paytm', 'upi_other', 'upi_qr'],
};

function db() {
  return getFirestore();
}

export async function fetchBatches(goalLabel?: string): Promise<BatchItem[]> {
  try {
    const snap = await getDocs(collection(db(), 'batches'));
    const items = snap.docs
      .map((d) => ({ id: d.id, ...(d.data() as Omit<BatchItem, 'id'>) }))
      .filter((b) => b.isEnabled !== false && Boolean(b.title));

    if (!goalLabel) return items;
    const tokens = goalLabel
      .toLowerCase()
      .split(/[-/, ]+/)
      .filter((t) => t.length >= 2);
    if (tokens.length === 0) return items;

    const matched = items.filter((b) => {
      const hay = `${(b.goalTags ?? []).join(' ')} ${b.classTag} ${b.board} ${b.title}`.toLowerCase();
      return tokens.some((t) => hay.includes(t));
    });
    return matched.length > 0 ? matched : items;
  } catch {
    return [];
  }
}

export async function fetchBatchById(batchId: string): Promise<BatchItem | null> {
  try {
    const snap = await getDoc(doc(db(), 'batches', batchId));
    if (!snap.exists()) return null;
    return { id: snap.id, ...(snap.data() as Omit<BatchItem, 'id'>) };
  } catch {
    return null;
  }
}

export async function fetchBatchChapters(batchId: string): Promise<BatchSubjectFolder[]> {
  try {
    const q = query(collection(db(), 'batch_chapters'), where('batchId', '==', batchId));
    const snap = await getDocs(q);
    return snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<BatchSubjectFolder, 'id'>) }));
  } catch {
    return [];
  }
}

export async function fetchAnnouncements(batchId?: string): Promise<AnnouncementItem[]> {
  try {
    const snap = await getDocs(collection(db(), 'announcements'));
    const all = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<AnnouncementItem, 'id'>) }));
    if (!batchId) return all;
    return all.filter((a) => a.batchId === batchId || a.batchId === 'all');
  } catch {
    return [];
  }
}

export async function fetchCoupons(): Promise<CouponItem[]> {
  try {
    const snap = await getDocs(collection(db(), 'coupons'));
    return snap.docs
      .map((d) => ({ code: d.id, ...(d.data() as Omit<CouponItem, 'code'>) }))
      .filter((c) => c.isActive);
  } catch {
    return [];
  }
}

export async function fetchPaymentConfig(): Promise<PaymentConfig> {
  try {
    const snap = await getDoc(doc(db(), 'payment_config', 'main'));
    if (!snap.exists()) return FALLBACK_PAYMENT_CONFIG;
    return { ...FALLBACK_PAYMENT_CONFIG, ...(snap.data() as Partial<PaymentConfig>) };
  } catch {
    return FALLBACK_PAYMENT_CONFIG;
  }
}
