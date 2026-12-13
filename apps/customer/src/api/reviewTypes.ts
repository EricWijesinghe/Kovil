/** Mirrors packages/api/openapi.yaml ReviewView / ReviewRequest / ReviewSummary / ReportRequest. */
export type FitSize = "SMALL" | "TRUE_TO_SIZE" | "LARGE";
export type ReportReason = "SPAM" | "ABUSE" | "FAKE" | "PERSONAL_INFO" | "OTHER" | "NOT_OWN_PHOTO";

export interface ReviewView {
  id: string;
  productId: string;
  rating: number;
  fit: FitSize | null;
  heightCm: number | null;
  weightKg: number | null;
  title: string | null;
  body: string;
  mediaKeys: string[];
  status: "PUBLISHED" | "HIDDEN";
  helpfulCount: number;
  sellerReply: string | null;
  sellerReplyAt: string | null;
  createdAt: string;
  updatedAt: string;
  /** Reviewer's usual size; only present with the body opt-in. */
  usualSize: string | null;
  /** True when loyalty granted points for this review (Point-rewarded review label). */
  pointsRewarded: boolean;
  /** Photos uploaded through the media module; legacy photos stay in mediaKeys. */
  photos?: ReviewPhoto[] | undefined;
}

export interface ReviewPhoto { id: string; thumbnailUrl?: string; mediumUrl?: string; largeUrl?: string }

export interface ReviewRequest {
  rating: number;
  fit?: FitSize | undefined;
  heightCm?: number | undefined;
  weightKg?: number | undefined;
  bodyOptIn?: boolean | undefined;
  title?: string | undefined;
  body?: string | undefined;
  mediaKeys?: string[] | undefined;
  /** READY REVIEW-purpose media uploads (POST /v1/media/uploads). */
  mediaIds?: string[] | undefined;
  usualSize?: string | undefined;
}

export interface ReviewSummary {
  averageRating: number | null;
  count: number;
  fit: { small: number; trueToSize: number; large: number };
}

export interface ReportRequest {
  reason: ReportReason;
  detail?: string | undefined;
}

export interface AppealRequest {
  body: string;
}
