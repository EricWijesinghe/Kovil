import { createApiClient, type ApiClient } from "./client";
import { env } from "./instance";
import type { Page } from "./types";
import { stepUpHeaders } from "../auth/stepUp";

// Contract: packages/api/openapi.yaml (review-reports, moderation, seller-applications). No admin returns endpoint exists yet.
export type ReportReason = "SPAM" | "ABUSE" | "FAKE" | "PERSONAL_INFO" | "OTHER" | "NOT_OWN_PHOTO";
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
  /** The author's appeal on the held review, or null. */
  appeal: { body: string; createdAt: string } | null;
}

export type KycLevel = "L0" | "L1" | "L2";
export type KycDocType = "BUSINESS_REG" | "SALES_REG" | "BANK_BOOK" | "EKYC_L2";

export interface KycDocument {
  type: KycDocType;
  status: string;
}

/** bizRegNoMasked keeps only the office and type codes (214-86-•••••). salesRegNo is null when not provided. */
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

export interface KycDocumentLink {
  docType: string;
  url: string;
  expiresAt: string;
}

/** One uploaded onboarding document with its per-document review state (openapi SellerApplicationDocument). */
export interface ApplicationDocument {
  docType: "BUSINESS_REG" | "SALES_REG" | "BANK_BOOK";
  status: "UPLOADED" | "REJECTED";
  reason: string | null;
}

export interface SellerApplication {
  id: string;
  shopName: string;
  status: ApplicationStatus;
  reviewNote: string | null;
  submittedAt: string;
  updatedAt: string;
  kyc: KycSummary;
  documents?: ApplicationDocument[];
}

export interface SellerKycDetail {
  id: string;
  shopName: string;
  kyc: KycSummary;
  history: KycHistoryEntry[];
  /** Seller's user account id: sanctions target users. */
  userPublicId: string;
  /** Contact person phone or email as entered at application. */
  contact: string;
}

export interface SellerWarning {
  kind: string;
  createdAt: string;
}

/** Last 30 days. Percent fields are one-decimal; exposureBlockedUntil is null when no block is active. */
export interface SellerQualityMetrics {
  soldOutRatePercent: number;
  soldOutLimitPercent: number;
  soldOutCancels: number;
  orders: number;
  claimRatePercent: number;
  claims: number;
  warningCount: number;
  warningLimit: number;
  exposureBlockedUntil: string | null;
  warnings: SellerWarning[];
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
  /** Short-lived link to one KYC document; needs a fresh step-up token. */
  applicationDocument: (id: string, docType: string, stepUpToken?: string) =>
    client.get<KycDocumentLink>(`/v1/admin/seller-applications/${id}/kyc-documents/${docType}`, undefined, stepUpHeaders(stepUpToken)),
  /** Seller KYC detail by seller public id (STAFF+). */
  sellerKyc: (sellerId: string) => client.get<SellerKycDetail>(`/v1/admin/sellers/${sellerId}/kyc`),
  /** Quality metrics and warning history for the last 30 days (STAFF+). */
  sellerMetrics: (sellerId: string) => client.get<SellerQualityMetrics>(`/v1/admin/sellers/${sellerId}/metrics`),
  /** Warn, restrict selling, or suspend the account. Permission trust:sanction:write. */
  issueSellerSanction: (body: SellerSanctionBody) => client.send<unknown>("POST", "/v1/admin/trust/sanctions", body),
  approveApplication: (id: string) => client.send<SellerApplication>("POST", `/v1/admin/seller-applications/${id}/approve`),
  rejectApplication: (id: string, reason: string) =>
    client.send<SellerApplication>("POST", `/v1/admin/seller-applications/${id}/reject`, { reason }),
  /** Rejects one uploaded document; the reason shows next to that slot on the seller's application (A-02). */
  rejectApplicationDocument: (id: string, docType: ApplicationDocument["docType"], reason: string) =>
    client.send<SellerApplication>("POST", `/v1/admin/seller-applications/${id}/documents/${docType}/reject`, { reason }),
});

export const opsApi = createOpsApi(createApiClient(env, navigator.language));
