import { createApiClient, type ApiClient } from "./client";
import { env } from "./instance";
import type { Page } from "./types";
import type { RevealedContact } from "./userLookup";

// Contract: packages/api/openapi.yaml (review-reports, moderation, seller-applications). No admin returns endpoint exists yet.
export type ReportReason = "SPAM" | "ABUSE" | "FAKE" | "PERSONAL_INFO" | "OTHER";
export type ReportStatus = "OPEN" | "UPHELD" | "DISMISSED";
export type ReviewVisibility = "PUBLISHED" | "HIDDEN";
export type ApplicationStatus = "REQUESTED" | "VERIFYING" | "APPROVED" | "REJECTED";

export interface ReportedReview {
  id: string;
  productId: string;
  rating: number;
  title: string | null;
  body: string;
  status: ReviewVisibility;
}

export interface ReportView {
  id: string;
  review: ReportedReview;
  reason: ReportReason;
  detail: string | null;
  status: ReportStatus;
  createdAt: string;
}

export type KycLevel = "L0" | "L1" | "L2";
export type KycDocType = "BUSINESS_REG" | "SALES_REG" | "EKYC_L2";

export interface KycDocument {
  type: KycDocType;
  status: string;
}

/** bizRegNoMasked shows only the last three characters. salesRegNo is null when not provided. */
export interface KycSummary {
  level: KycLevel;
  bizRegNoMasked: string;
  salesRegNo: string | null;
  documents: KycDocument[];
}

export interface KycHistoryEntry {
  status: ApplicationStatus;
  reviewNote: string | null;
  submittedAt: string;
  updatedAt: string;
}

export interface SellerApplication {
  id: string;
  status: ApplicationStatus;
  reviewNote: string | null;
  submittedAt: string;
  updatedAt: string;
  kyc: KycSummary;
}

/** Last 30 days: sold-out cancels over orders. Rate is 0 when the seller has no orders. */
export interface SellerQuality {
  orders: number;
  soldOutCancels: number;
  soldOutRatePercent: number;
}

/** Penalty ledger row: automatic sold-out warning or a staff exposure block (expires). */
export interface PenaltyEntry {
  kind: "SOLD_OUT_WARNING" | "EXPOSURE_BLOCK";
  reason: string | null;
  createdAt: string;
  expiresAt: string | null;
}

/** Trust sanction on the seller's account, newest first. */
export interface SanctionEntry {
  id: string;
  kind: "WARN" | "LISTING_REMOVAL" | "SELLING_SUSPENSION" | "ACCOUNT_SUSPENSION";
  status: "ACTIVE" | "LIFTED";
  startsAt: string;
  expiresAt: string | null;
}

export interface SellerKycDetail {
  id: string;
  shopName: string;
  kyc: KycSummary;
  history: KycHistoryEntry[];
  /** Seller's user account id: sanctions target users. */
  userPublicId: string;
  quality: SellerQuality;
  penalties: PenaltyEntry[];
}

export type SellerSanctionKind = "WARN" | "SELLING_SUSPENSION" | "ACCOUNT_SUSPENSION";

/** Mirrors TrustDtos.SanctionRequest; reason is required (max 500). */
export interface SellerSanctionBody {
  subjectType: "USER";
  targetPublicId: string;
  kind: SellerSanctionKind;
  reason: string;
}

export const createOpsApi = (client: ApiClient) => ({
  reports: (cursor?: string) => client.get<Page<ReportView>>("/v1/admin/review-reports", { cursor }),
  /** Hiding requires a reason (server returns 400 without one). */
  moderateReview: (reviewId: string, status: ReviewVisibility, reason?: string) =>
    client.send<ReportedReview>("PUT", `/v1/admin/reviews/${reviewId}/moderation`, { status, reason }),
  /** UPHOLD hides the reported review; DISMISS keeps it. */
  resolveReport: (reportId: string, action: "UPHOLD" | "DISMISS") =>
    client.send<void>("POST", `/v1/admin/review-reports/${reportId}/resolve`, { action }),

  sellerApplications: (cursor?: string) => client.get<Page<SellerApplication>>("/v1/admin/seller-applications", { cursor }),
  /** Seller KYC detail by seller public id (STAFF+). */
  sellerKyc: (sellerId: string) => client.get<SellerKycDetail>(`/v1/admin/sellers/${sellerId}/kyc`),
  /** Warn, restrict selling, or suspend the account. Permission trust:sanction:write. */
  issueSellerSanction: (body: SellerSanctionBody) => client.send<unknown>("POST", "/v1/admin/trust/sanctions", body),
  /** Trust sanction history for the seller's account (permission trust:review:read). */
  sellerSanctions: (userPublicId: string) =>
    client.get<SanctionEntry[]>("/v1/admin/trust/sanctions", { userId: userPublicId }),
  /** Exposure limit: blocks new product exposure for 14 days. Audited. */
  exposureBlock: (sellerId: string, reason: string) =>
    client.send<void>("POST", `/v1/admin/sellers/${sellerId}/exposure-block`, { reason }),
  /** Contact reveal (email, phone). Needs support:pii:reveal, a step-up token and a reason. */
  revealSellerContact: (sellerId: string, reason: string, stepUpHeaders?: Record<string, string>) =>
    client.send<RevealedContact>("POST", `/v1/admin/sellers/${sellerId}/pii-reveal`, { reason }, stepUpHeaders),
  approveApplication: (id: string) => client.send<SellerApplication>("POST", `/v1/admin/seller-applications/${id}/approve`),
  rejectApplication: (id: string, reason: string) =>
    client.send<SellerApplication>("POST", `/v1/admin/seller-applications/${id}/reject`, { reason }),
});

export const opsApi = createOpsApi(createApiClient(env, navigator.language));
