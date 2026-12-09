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
  /** Set only when REJECTED: the applicant's own entries, to correct and resubmit (S-02). */
  draft?: SellerApplicationEntries | null;
  submittedAt: string;
  updatedAt: string;
}

/** Mirrors openapi.yaml SellerApplicationDraft as returned to the applicant. */
export interface SellerApplicationEntries {
  businessType: "INDIVIDUAL" | "CORP";
  displayName: string;
  regNo: string;
  salesRegNo?: string | null;
  representative: string;
  contact: string;
  address: { road: string; detail?: string | null; postalCode: string };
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
