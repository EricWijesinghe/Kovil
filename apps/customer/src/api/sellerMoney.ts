import { apiRequest } from "./client";

/** Contract enums: openapi.yaml KycStatus, SellerProfile.tier, SellerApplication.status, Payout.status. */
export type KycStatus = "NONE" | "L1" | "PENDING_L2" | "L2_APPROVED" | "L2_REJECTED";
export type SellerTier = "L0" | "L1" | "L2";
export type ApplicationStatus = "REQUESTED" | "VERIFYING" | "APPROVED" | "REJECTED";
export type PayoutStatus = "PROPOSED" | "APPROVED" | "SENT" | "FAILED" | "REJECTED";

export interface SellerApplication {
  id: string;
  status: ApplicationStatus;
  reviewNote: string | null;
  submittedAt: string;
  updatedAt: string;
}

export interface SellerProfile {
  displayName: string;
  businessType: "INDIVIDUAL" | "CORP";
  businessNoMasked: string;
  salesRegNoMasked: string | null;
  kycStatus: KycStatus;
  tier: SellerTier;
  payoutStatus: "APPROVAL_REQUIRED" | "PARTIALLY_APPROVED" | "APPROVED";
}

export interface SellerBalance {
  availableKrw: number;
  reservedKrw: number;
  pendingKrw: number;
  paidOutKrw: number;
}

/** Empty body when no account is set; the client then yields undefined. */
export interface PayoutAccount {
  bankCode?: string;
  maskedAccount?: string;
  setAt?: string;
  holdEndsAt?: string;
}

export interface PayoutAccountRequest {
  bankCode: string;
  accountNo: string;
}

export interface Payout {
  id: string;
  sellerId: string;
  amountKrw: number;
  status: PayoutStatus;
  proposedAt: string;
  decidedAt: string | null;
}

export const getMySellerApplication = (token: string) =>
  apiRequest<SellerApplication>("/v1/seller-applications/me", { token });

export const getMySellerProfile = (token: string) =>
  apiRequest<SellerProfile>("/v1/seller/profile", { token });

export const getSellerBalance = (token: string) =>
  apiRequest<SellerBalance>("/v1/seller/balance", { token });

export const getPayoutAccount = (token: string) =>
  apiRequest<PayoutAccount | undefined>("/v1/seller/payout-account", { token });

/** PUT is idempotent, so no Idempotency-Key. Restarts the 24 h hold server-side. */
export const setPayoutAccount = (token: string, body: PayoutAccountRequest) =>
  apiRequest<PayoutAccount>("/v1/seller/payout-account", { method: "PUT", token, body });

/** One seller order: split at order time, with the take rates snapshot stored with it (basis points). */
export interface SettlementLine {
  sellerOrderId: string;
  orderId: string;
  createdAt: string;
  status: "PENDING" | "RELEASED" | "REVERSED";
  grossKrw: number;
  commissionKrw: number;
  pgFeeKrw: number;
  payableKrw: number;
  refundedPayableKrw: number;
  commissionRateBp: number;
  pgFeeRateBp: number;
  /** Read-only: seller coupon discount applied to this order (S2-12). */
  sellerCouponDiscountKrw: number;
  /** Scheduled settlement day (release_at); null once the order is no longer pending. */
  releaseAt: string | null;
  releasedAt: string | null;
  /** OVERSEAS_CARD, DOMESTIC_CARD or BANK_TRANSFER; null when no payment row exists. */
  paymentMethod: string | null;
}

export interface SettlementStatement {
  from: string;
  to: string;
  expectedKrw: number;
  completedKrw: number;
  grossKrw: number;
  commissionKrw: number;
  pgFeeKrw: number;
  lines: SettlementLine[];
}

/** Default period is the last 30 Seoul days on the server. */
export const getSettlementStatement = (token: string) =>
  apiRequest<SettlementStatement>("/v1/seller/settlements", { token });

export const listMyPayouts = (token: string) =>
  apiRequest<Payout[]>("/v1/seller/payouts", { token });

export type SellerDocType = "BUSINESS_REG" | "SALES_REG";

/** One onboarding document; rejectReason is the reviewer's refusal for that document, when set. */
export interface SellerDocumentView {
  docType: SellerDocType;
  mediaId: string;
  rejectReason: string | null;
}

export const listMySellerDocuments = (token: string) =>
  apiRequest<SellerDocumentView[]>("/v1/seller-applications/me/documents", { token });

export type FeeKind = "SALES" | "PAYMENT";

/** Published fee-rate change (S-34). Rates are basis points; categoryName is null for payment fees. */
export interface FeeNotice {
  kind: FeeKind;
  categoryId: number | null;
  categoryName: string | null;
  method: string | null;
  previousRateBp: number | null;
  rateBp: number;
  effectiveFrom: string;
  publishedAt: string;
}

export type WarningKind = "SOLD_OUT_WARNING" | "EXPOSURE_BLOCK";

export interface SellerWarnings {
  count: number;
  threshold: number;
  blockDays: number;
  exposureBlockedUntil: string | null;
  history: { kind: WarningKind; createdAt: string }[];
}

export const getFeeNotices = (token: string) =>
  apiRequest<FeeNotice[]>("/v1/seller/settlements/fee-notices", { token });

export const getSellerWarnings = (token: string) =>
  apiRequest<SellerWarnings>("/v1/seller/warnings", { token });
