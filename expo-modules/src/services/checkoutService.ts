import { getAuth } from 'firebase/auth';
import {
  addDoc,
  collection,
  doc,
  getDoc,
  getFirestore,
  serverTimestamp,
} from 'firebase/firestore';
import { BatchItem, CouponItem, OrderSubmissionResult, PaymentConfig } from '../types/batch';

export function calculateCouponDiscount(salePriceInr: number, coupon: CouponItem): number {
  if (!coupon.isActive || salePriceInr < coupon.minOrderInr || salePriceInr <= 0) return 0;
  const pct = coupon.discountPercent > 0 ? Math.floor((salePriceInr * coupon.discountPercent) / 100) : 0;
  return Math.min(salePriceInr, Math.max(pct, coupon.flatDiscountInr ?? 0));
}

export async function validateCouponOrReferral(
  rawCode: string,
  salePriceInr: number
): Promise<{ code: string; discountInr: number }> {
  const code = rawCode.trim().toUpperCase();
  if (!/^[A-Z0-9_-]{4,24}$/.test(code)) {
    throw new Error('Enter a valid coupon or referral code.');
  }
  const db = getFirestore();
  const auth = getAuth();

  // Check Admin coupons/{code}
  const couponSnap = await getDoc(doc(db, 'coupons', code));
  if (couponSnap.exists()) {
    const coupon = { code, ...(couponSnap.data() as Omit<CouponItem, 'code'>) };
    if (coupon.isActive) {
      if (salePriceInr < coupon.minOrderInr) {
        throw new Error(`Minimum order ₹${coupon.minOrderInr} required for ${code}.`);
      }
      return { code, discountInr: calculateCouponDiscount(salePriceInr, coupon) };
    }
  }

  // Check 50% friend referral code in referrals/{code}
  const refSnap = await getDoc(doc(db, 'referrals', code));
  if (!refSnap.exists()) {
    throw new Error(`Code '${code}' is invalid or expired.`);
  }
  const refData = refSnap.data();
  if (refData?.ownerUserId === auth.currentUser?.uid) {
    throw new Error('You cannot apply your own referral code.');
  }
  const percent = Number(refData?.discountPercent ?? 50);
  const discountInr = Math.min(salePriceInr, Math.floor((salePriceInr * percent) / 100));
  return { code, discountInr };
}

export function buildUpiIntentUri(params: {
  upiId: string;
  merchantName: string;
  amountInr: number;
  orderCode: string;
  note?: string;
}): string {
  const amount = `${Math.max(1, Math.round(params.amountInr))}.00`;
  const qs = new URLSearchParams({
    pa: params.upiId.trim(),
    pn: params.merchantName.trim(),
    am: amount,
    cu: 'INR',
    tr: params.orderCode.trim(),
    tn: `${params.note ?? 'DevSam Academy'} (${params.orderCode})`.slice(0, 60),
  });
  return `upi://pay?${qs.toString()}`;
}

export async function submitUpiOrder(params: {
  batch: BatchItem;
  paymentConfig: PaymentConfig;
  orderCode: string;
  couponCode?: string | null;
  discountInr: number;
  utrNumber: string;
}): Promise<OrderSubmissionResult> {
  const cleanUtr = params.utrNumber.replace(/[^a-zA-Z0-9]/g, '').toUpperCase();
  if (cleanUtr.length < 12 || cleanUtr.length > 22) {
    throw new Error('Enter a valid 12–22 character alphanumeric UTR / Ref ID.');
  }

  const user = getAuth().currentUser;
  if (!user) {
    throw new Error('Please sign in to submit your order.');
  }

  const finalAmountInr = Math.max(0, Math.round(params.batch.salePriceInr - params.discountInr));
  const payload: Record<string, unknown> = {
    userId: user.uid,
    userName: (user.displayName ?? 'Student').slice(0, 100),
    userEmail: (user.email ?? 'student@devsamacademy.in').slice(0, 120),
    itemId: params.batch.id,
    itemType: 'COURSE',
    itemTitle: params.batch.title.slice(0, 160),
    mrpInr: Math.max(0, Math.round(params.batch.mrpInr)),
    salePriceInr: Math.max(0, Math.round(params.batch.salePriceInr)),
    discountInr: Math.max(0, Math.round(params.discountInr)),
    finalAmountInr,
    orderCode: params.orderCode.slice(0, 32),
    upiIdUsed: params.paymentConfig.upiId.slice(0, 120),
    paymentNote: `Order ${params.orderCode} - ${params.batch.classTag}`.slice(0, 200),
    paymentMethod: 'UPI_MANUAL',
    utrNumber: cleanUtr,
    status: 'PENDING_VERIFICATION',
    createdAt: serverTimestamp(),
  };

  if (params.couponCode) {
    payload.couponCode = params.couponCode.trim().toUpperCase().slice(0, 32);
  }
  if (params.batch.bannerUrl) {
    payload.batchBannerUrl = params.batch.bannerUrl.slice(0, 500);
  }

  const ref = await addDoc(collection(getFirestore(), 'orders'), payload);
  return {
    orderId: ref.id,
    orderCode: params.orderCode,
    status: 'PENDING_VERIFICATION',
    finalAmountInr,
    utrNumber: cleanUtr,
  };
}
