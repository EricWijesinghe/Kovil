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

/** KR top size with its reference US/EU/UK/JP sizes (reference only). */
export interface SizeReference {
  kr: string;
  us: string;
  eu: string;
  uk: string;
  jp: string;
}

export interface ReviewItem {
  id: string;
  title: string;
  shopName: string;
  priceKrw: number;
  status: ListingStatus;
  submittedAt: string;
  updatedAt: string;
  thumbnailUrl: string | null;
  categoryName: string | null;
  /** Seller's language code; the title is shown in the admin's language. */
  sourceLocale: string;
  sizeConversions: SizeReference[];
  /** Translation paired with the original title on the a-today card; null until translated. */
  translatedTitle?: string | null;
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

/** Review-screen tab counts for one Seoul day. */
export interface ReviewTabCounts {
  registered: number;
  edited: number;
  reported: number;
}

/** Derived seller state: a restriction is an unexpired exposure block; a suspension is an active sanction. */
export type SellerStatusFilter = "ACTIVE" | "RESTRICTED" | "SUSPENDED";

export interface SellerItem {
  id: string;
  shopName: string;
  kyc: KycStatus;
  createdAt: string;
  /** Connected management solution (e.g. 사방넷); null when none is connected. */
  solutionName: string | null;
  sellerStatus: SellerStatusFilter;
}

export interface SellerCounts {
  applications: number;
  active: number;
  restricted: number;
  suspended: number;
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
  /** Seller profile public id: opens the seller detail where the phone reveal lives. */
  sellerPublicId: string | null;
  status: string;
  trackingNo: string | null;
  type: TrackingAnomalyType;
  since: string | null;
  /** Seller shop name for the 판매자 column; null when the profile is gone. */
  shopName?: string | null;
  /** Carrier code shown before the waybill (e.g. HANJIN → 한진). */
  carrierCode?: string | null;
}

/** Staff order detail (A-17): totals, seller groups and payment receipts. Buyer is a public id. */
export interface AdminOrderDetail {
  id: string;
  orderNo: string;
  status: string;
  itemsKrw: number;
  discountKrw: number;
  shippingKrw: number;
  totalKrw: number;
  buyerId: string | null;
  createdAt: string;
  paidAt: string | null;
  sellers: { id: string; sellerId: number; status: string; carrierCode: string | null; trackingNo: string | null; shippedAt: string | null; commissionRateBp: number | null; pgFeeRateBp: number | null }[];
  payments: { paymentId: string; method: string; amountKrw: number; approvedAt: string | null; status: string; cardReceiptUrl: string | null; cashReceiptUrl: string | null; cardBrand: string | null; cardLast4: string | null }[];
  /** Status moments from the order and seller-order timestamps, oldest first. */
  history: { status: string; at: string }[];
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
  emailMasked: string | null;
  roles: Role[];
  status: UserStatus;
  twoFactorEnabled?: boolean;
  lastAction?: string | null;
  lastActionAt?: string | null;
  staffPreset?: "REVIEW" | "CS" | null;
}

export type UserStatus = "ACTIVE" | "SUSPENDED" | "LOCKED" | "DELETED";

/** View model: `role` is the highest granted role (screens gate on one role). */
export interface AdminUser {
  id: string;
  displayName: string;
  phoneMasked: string | null;
  emailMasked: string | null;
  role: Role;
  status: UserStatus;
  twoFactorEnabled: boolean;
  lastAction: string | null;
  lastActionAt: string | null;
  /** Staff permission preset (검수 = REVIEW, CS = CS); null unless the account is STAFF with one. */
  staffPreset: "REVIEW" | "CS" | null;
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

/** Console home: open work per KPI plus one point per KST day for the 14-day trend. */
export interface AdminDashboard {
  kpis: {
    delayedReplyChats: number;
    helpRequests: number;
    trackingAnomalies: number;
    reportedPosts: number;
    sellerApplications: number;
    productsToday: number;
    productsTouchedToday: number;
    productsReviewedPct: number;
    autoHiddenPosts: number;
    trackingMissingEntry: number;
    trackingNotCollected: number;
    trackingOther: number;
  };
  commerce: {
    sales: { date: string; totalKrw: number }[];
    domesticCardPct: number;
    overseasCardPct: number;
    transferPct: number;
    signups: { date: string; newCustomers: number }[];
    surveyCompletePct: number;
    firstPurchasePct: number;
  };
  trend: {
    date: string;
    delayedReplyChats: number;
    helpRequests: number;
    reportedPosts: number;
    sellerApplications: number;
  }[];
}

/** Access token only: the refresh token is an HttpOnly cookie and never reaches script. */
export interface StaffSession {
  accessToken: string;
  refreshToken: null;
}

export interface TotpSetup {
  secret: string;
  otpauthUri: string;
}

export interface RecoveryCodes {
  codes: string[];
}

/** Client-built PublicKeyCredentialCreationOptions inputs (see webauthn.ts createPasskey). */
export interface PasskeyRegistrationOptions {
  challengeId: string;
  challenge: string;
  rpId: string;
  userId: string;
  displayName: string;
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

/** Mirrors SettlementDtos.WeeklyStatement. commissionKrw = sales + payment commission. */
export interface WeeklyStatement {
  weekStart: string;
  weekEnd: string;
  paymentKrw: number;
  refundKrw: number;
  commissionKrw: number;
  salesCommissionKrw: number;
  paymentCommissionKrw: number;
  couponPointKrw: number;
  statementKrw: number;
  sellerPayableKrw: number;
  payoutKrw: number;
  netPayableKrw: number;
  payoutBatchId: string | null;
  /** false for a live figure that has not been saved for the week yet. */
  persisted: boolean;
}

/** Mirrors AdminRefundDtos.PgCancelCheck. pgStatus is null unless the PG was asked. */
export interface PgCancelCheck {
  paymentId: string;
  businessDaysElapsed: number;
  eligible: boolean;
  pgStatus: string | null;
  refundedKrw: number;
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
  changedBy: number | null;
  changedAt: string | null;
};

export type PaymentFeeMethod = "OVERSEAS_CARD" | "DOMESTIC_CARD" | "BANK_TRANSFER";

/** Payment-method (PG charge) version (A-09). */
/** PG contract rate in bp from the settings registry; null when not set. */
export type PgContractRate = { rateBp: number | null };

export type PaymentFee = {
  id: string;
  method: PaymentFeeMethod;
  version: number;
  rateBp: number;
  effectiveFrom: string;
  pending: boolean;
  changedBy: number | null;
  changedAt: string | null;
};

export type FeeChangeResult = { id: string; version: number; effectiveFrom: string };
