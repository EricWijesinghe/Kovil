import type { Role } from "../auth/policy";

// Hand-written from openapi.yaml v0.2.0 until packages/api generation covers the admin schemas.
export interface Me {
  id: string;
  displayName: string;
  role: Role;
  mfaEnrolled: boolean;
}

export type Lang = string;
export type ListingStatus = "PENDING_REVIEW" | "LIVE" | "REJECTED" | "TAKEN_DOWN";
export type KycStatus = "NONE" | "L1" | "PENDING_L2" | "L2_APPROVED" | "L2_REJECTED";

export interface ReviewItem {
  id: string;
  title: string;
  shopName: string;
  priceKrw: number;
  status: ListingStatus;
  submittedAt: string;
  updatedAt: string;
}

export interface CategorySuggestion {
  categoryId: string;
  categoryName: string;
  confidence: number;
  source: "RULES" | "EMBEDDING";
}

export interface ReviewDetail extends ReviewItem {
  description: string;
  images: string[];
  sourceLocale: Lang;
  categorySuggestion: CategorySuggestion | null;
}

export interface SellerItem {
  id: string;
  shopName: string;
  kyc: KycStatus;
  createdAt: string;
}

/** Admin order row (openapi.yaml AdminOrderItem, P3). Buyer is an id only: no PII in the console list. */
export interface AdminOrderItem {
  id: string;
  orderNo: string;
  status: string;
  totalKrw: number;
  buyerId: string;
  sellerCount: number;
  createdAt: string;
}

/** Invoice monitor categories (spec 2.13, A-14). */
export type TrackingAnomalyType = "MISSING_ENTRY" | "NOT_COLLECTED_48H" | "DELIVERED_NO_COLLECTION" | "DUPLICATE_TRACKING";

/** One monitor row: a seller order matching one category. `since` is the instant the rule measured from. */
export interface TrackingAnomalyItem {
  sellerOrderId: string;
  orderNo: string;
  sellerId: number;
  status: string;
  trackingNo: string | null;
  type: TrackingAnomalyType;
  since: string | null;
}



/** Contract AdminMe (openapi components.schemas.AdminMe). */
export interface AdminMeDto {
  id: string;
  displayName: string;
  roles: Role[];
  mfaEnrolled: boolean;
}

/** Contract AdminUserItem. */
export interface AdminUserDto {
  id: string;
  displayName: string;
  phoneMasked: string | null;
  roles: Role[];
  status: UserStatus;
}

export type UserStatus = "ACTIVE" | "LOCKED" | "DELETED";

/** View model: `role` is the highest granted role (screens gate on one role). */
export interface AdminUser {
  id: string;
  displayName: string;
  phoneMasked: string | null;
  role: Role;
  status: UserStatus;
}

/** Contract SystemSetting. `value` is any JSON value. */
export interface SettingItem {
  key: string;
  value: unknown;
  critical: boolean;
  updatedAt: string;
}

/** Contract ChangeRequest, returned with 202 for critical keys. */
export interface ChangeRequest {
  id: string;
  settingKey: string;
  proposedValue: unknown;
  status: "PENDING" | "APPLIED" | "CANCELLED";
  requestedAt: string;
  applicableAt: string;
  appliedAt: string | null;
}

/** Contract AuditEntry. */
export interface AuditEntry {
  id: string;
  occurredAt: string;
  actorId: string | null;
  actorRole?: Role;
  action: string;
  targetType: string;
  targetId: string | null;
  requestId: string;
  before: Record<string, unknown> | null;
  after: Record<string, unknown> | null;
}

export interface KpiSummary {
  pendingProducts: number;
  liveProducts: number;
  pendingSellers: number;
  activeUsers: number;
}

export interface Page<T> {
  items: T[];
  nextCursor: string | null;
}

export interface PasskeyRequestJson {
  challenge: string;
  rpId?: string;
  timeout?: number;
  userVerification?: UserVerificationRequirement;
  allowCredentials?: { id: string; type: "public-key" }[];
}

export interface LoginChallenge {
  challengeId: string;
  /** Null when the account has no passkey enrolled. */
  passkey: PasskeyRequestJson | null;
  totpAllowed: boolean;
}

export type PayoutStatus = "PROPOSED" | "APPROVED" | "SENT" | "FAILED" | "REJECTED";

export interface Payout {
  id: string;
  sellerId: string;
  amountKrw: number;
  status: PayoutStatus;
  proposedBy: number;
  approvedBy: number | null;
  proposedAt: string;
  decidedAt: string | null;
}

export interface RefundLine {
  refundId: string;
  amountKrw: number;
  createdAt: string;
  approvalNo: string | null;
}

export interface PaymentRefunds {
  paymentId: string;
  orderId: string;
  status: string;
  overseasCard: boolean;
  amountKrw: number;
  refundedKrw: number;
  canceledAt: string | null;
  refunds: RefundLine[];
}

/** Virtual account and its deposit status (state = payment intent state). */
export interface VirtualAccountRow {
  intentId: string;
  orderId: string;
  amountKrw: number;
  state: string;
  bankCode: string;
  accountNumber: string;
  dueAt: string | null;
  createdAt: string | null;
}

export type PaymentExceptionKind = "OVERPAYMENT" | "AMOUNT_MISMATCH" | "REFUND_ACCOUNT_ERROR";

export interface PaymentExceptionRow {
  id: string;
  kind: PaymentExceptionKind;
  orderId: string;
  paymentId: string | null;
  amountKrw: number;
  status: string;
  detail: string | null;
  createdAt: string;
}

/** Body of POST /v1/admin/payments/exceptions/{id}/refund. */
export interface ExceptionRefundBody {
  reason: string;
  refundAccount?: { bankCode: string; accountNumber: string; holderName: string };
}

/** One payment of an order in the staff order detail (OrderPaymentSummary). */
export interface OrderPaymentSummary {
  paymentId: string;
  status: string;
  amountKrw: number;
  refundedKrw: number;
  overseasCard: boolean;
  canceledAt: string | null;
}

/** One step of the order timeline. */
export interface OrderStatusEvent {
  status: string;
  at: string;
}

/** Staff order detail (AdminOrderDetail). Buyer is an id only. */
export interface AdminOrderDetail {
  id: string;
  orderNo: string;
  status: string;
  itemsKrw: number;
  discountKrw: number;
  shippingKrw: number;
  totalKrw: number;
  buyerId: string;
  createdAt: string;
  paidAt: string | null;
  payments: OrderPaymentSummary[];
  refundedKrw: number;
  history: OrderStatusEvent[];
}

/** PG check of an overseas card cancel after 10 business days (PgCancelCheck). */
export interface PgCancelCheck {
  paymentId: string;
  businessDaysElapsed: number;
  pgStatus: string;
  pgCanceled: boolean;
}

/** One seller's weekly statement; payableKrw = payment - sales commission - payment commission + coupon/point cover. */
export interface SellerWeeklyStatement {
  id: string;
  sellerId: string;
  weekStart: string;
  weekEnd: string;
  paymentKrw: number;
  salesCommissionKrw: number;
  paymentCommissionKrw: number;
  couponPointKrw: number;
  payableKrw: number;
  payoutId: string | null;
}

/** Staff queue row for a reported community post (ReportedPost). */
export interface ReportedPost {
  postId: string;
  kind: string;
  status: "VISIBLE" | "HIDDEN" | "DELETED";
  reportCount: number;
  authorId: string;
  bodyExcerpt: string;
  createdAt: string;
}

export interface WeeklyStatement {
  weekStart: string;
  weekEnd: string;
  paymentKrw: number;
  refundKrw: number;
  commissionKrw: number;
  sellerPayableKrw: number;
  payoutKrw: number;
  netPayableKrw: number;
}

export interface ReconciliationReport {
  date: string;
  journals: { eventType: string; journals: number; pgClearingKrw: number }[];
  unbalancedJournals: number;
  paymentsKrw: number;
  pgClearingPostedKrw: number;
}

/** Sales commission version; categoryId null is the default rate (A-08, A-10). */
export type FeeVersion = {
  id: string;
  categoryId: number | null;
  categorySlug: string | null;
  version: number;
  rateBp: number;
  pgPassThroughBp: number;
  effectiveFrom: string;
  pending: boolean;
};

export type PaymentFeeMethod = "OVERSEAS_CARD" | "DOMESTIC_CARD" | "BANK_TRANSFER";

/** Payment-method (PG charge) version (A-09). */
export type PaymentFee = {
  id: string;
  method: PaymentFeeMethod;
  version: number;
  rateBp: number;
  effectiveFrom: string;
  pending: boolean;
};

export type FeeChangeResult = { id: string; version: number; effectiveFrom: string };
