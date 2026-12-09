import { ApiError, apiRequest } from "./client";
import { API_BASE_URL } from "./config";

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
  /** Purchase-confirmed time (seller order), null before confirmation. */
  confirmedAt: string | null;
  /** Scheduled settlement time for a pending line, null once released or when not scheduled. */
  releaseAt: string | null;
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

/** Same default period as the statement, as CSV text for sharing. */
export async function getSettlementStatementCsv(token: string | undefined): Promise<string> {
  const res = await fetch(`${API_BASE_URL}/v1/seller/settlements/statement.csv`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!res.ok) throw new ApiError(res.status, "statementDownloadFailed");
  return res.text();
}

export const listMyPayouts = (token: string) =>
  apiRequest<Payout[]>("/v1/seller/payouts", { token });
