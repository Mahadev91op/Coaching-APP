export interface ReferralConfig {
  id?: string;
  isEnabled: boolean;
  discountPercent: number;
  maxDiscountInr: number;
  minOrderInr: number;
  promoCode?: string;
  headline?: string;
  description?: string;
  rewardNote?: string;
}

export interface OrderRecord {
  id: string;
  itemId: string;
  itemType: 'COURSE' | 'NOTE';
  itemTitle: string;
  mrpInr: number;
  salePriceInr: number;
  discountInr: number;
  finalAmountInr: number;
  couponCode?: string | null;
  orderCode?: string;
  razorpayOrderId?: string | null;
  razorpayPaymentId?: string | null;
  paymentStatus?: 'PAYMENT_PENDING' | 'CAPTURED' | 'VERIFIED' | 'FAILED' | '';
  paymentMethod: 'RAZORPAY' | 'UPI_MANUAL';
  utrNumber: string;
  status: 'PAYMENT_PENDING' | 'PENDING_VERIFICATION' | 'APPROVED' | 'REJECTED';
  createdAt?: string | number | null;
}

export function computeReferralDiscount(config: ReferralConfig, orderAmountInr: number): number {
  if (!config.isEnabled || config.discountPercent <= 0 || orderAmountInr <= 0) return 0;
  if (orderAmountInr < (config.minOrderInr || 0)) return 0;
  const pct = Math.min(90, Math.max(1, config.discountPercent));
  const raw = Math.floor((orderAmountInr * pct) / 100);
  const capped = config.maxDiscountInr > 0 ? Math.min(raw, config.maxDiscountInr) : raw;
  return Math.min(orderAmountInr, capped);
}
