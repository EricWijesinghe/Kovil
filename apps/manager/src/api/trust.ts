import type { ApiClient } from "./client";
import type { Page, TakedownReason } from "./ops";

// Three report queues the console splits over screens: product/user reports (trust), review reports, community reports.
export interface TrustReport {
  id: string;
  subjectType: "PRODUCT" | "USER";
  targetPublicId: string;
  reason: "COUNTERFEIT" | "PROHIBITED" | "FRAUD" | "HARASSMENT" | "OTHER";
  status: "OPEN" | "ACTIONED" | "DISMISSED";
  createdAt: string;
}

export interface ReviewReport {
  id: string;
  review: {
    id: string;
    productId: string;
    rating: number;
    title: string | null;
    body: string;
    status: "PUBLISHED" | "HIDDEN";
  };
  reason: "SPAM" | "ABUSE" | "FAKE" | "PERSONAL_INFO" | "OTHER";
  detail: string | null;
  status: "OPEN" | "UPHELD" | "DISMISSED";
  createdAt: string;
}

export interface ReportedPost {
  postId: string;
  kind: string;
  status: "VISIBLE" | "HIDDEN" | "DELETED";
  reportCount: number;
  bodyPreview: string;
  authorId: string;
  createdAt: string;
}

/** ACTION on a product report takes the listing down with a coded reason; DISMISS keeps it (A-07). */
export type TrustDecision =
  | { decision: "DISMISS" }
  | {
      decision: "ACTION";
      kind: "LISTING_REMOVAL" | "ACCOUNT_SUSPENSION";
      reason: string;
      takedownReason?: TakedownReason;
    };

export const createTrustApi = (api: ApiClient) => ({
  trustReports: () => api.get<TrustReport[]>("/v1/admin/trust/reports"),
  decideTrustReport: (id: string, body: TrustDecision) =>
    api.send<TrustReport>("POST", `/v1/admin/trust/reports/${encodeURIComponent(id)}/decision`, body),

  reviewReports: (cursor?: string) => api.get<Page<ReviewReport>>("/v1/admin/review-reports", { cursor }),
  /** UPHOLD hides the reported review; DISMISS keeps it. */
  resolveReviewReport: (id: string, action: "UPHOLD" | "DISMISS") =>
    api.send<void>("POST", `/v1/admin/review-reports/${encodeURIComponent(id)}/resolve`, { action }),

  communityReports: () => api.get<ReportedPost[]>("/v1/admin/community/reports", { limit: "50" }),
  hidePost: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/hide`),
  restorePost: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/restore`),
  deletePost: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/delete`),
});

export type TrustApi = ReturnType<typeof createTrustApi>;
