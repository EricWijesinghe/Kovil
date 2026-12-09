import { apiRequest } from "./client";
import type { CursorPage } from "./commerceTypes";
import { USE_MOCK } from "./config";
import type { AppealRequest, ReportRequest, ReviewRequest, ReviewSummary, ReviewView } from "./reviewTypes";

const EMPTY_SUMMARY: ReviewSummary = { averageRating: null, count: 0, fit: { small: 0, trueToSize: 0, large: 0 } };
const pageQuery = (cursor?: string) => `?limit=20${cursor ? `&cursor=${encodeURIComponent(cursor)}` : ""}`;
const reviewPath = (id: string) => `/v1/reviews/${encodeURIComponent(id)}`;

// shortcut: mock mode (no EXPO_PUBLIC_API_URL, dev only) returns empty reviews and no writes, so the UI renders its empty state.
export async function listProductReviews(productId: string, cursor?: string, locale?: string): Promise<CursorPage<ReviewView>> {
  if (USE_MOCK) return { items: [], nextCursor: null };
  return apiRequest<CursorPage<ReviewView>>(`/v1/products/${encodeURIComponent(productId)}/reviews${pageQuery(cursor)}`, { locale });
}

export async function getProductReviewSummary(productId: string, locale?: string): Promise<ReviewSummary> {
  if (USE_MOCK) return EMPTY_SUMMARY;
  return apiRequest<ReviewSummary>(`/v1/products/${encodeURIComponent(productId)}/review-summary`, { locale });
}

export const createProductReview = (token: string, productId: string, body: ReviewRequest) =>
  apiRequest<ReviewView>(`/v1/products/${encodeURIComponent(productId)}/reviews`, { method: "POST", token, body });

/** Server decides: eligible only for a verified buyer with a delivered line of this product. */
export interface ReviewEligibility { eligible: boolean; orderId: string | null; sellerOrderId: string | null }

export const getMyReviewEligibility = (token: string, productId: string) =>
  apiRequest<ReviewEligibility>(`/v1/me/review-eligibility?productId=${encodeURIComponent(productId)}`, { token });

export const listMyReviews = (token: string, cursor?: string) =>
  apiRequest<CursorPage<ReviewView>>(`/v1/me/reviews${pageQuery(cursor)}`, { token });

export const updateMyReview = (token: string, reviewId: string, body: ReviewRequest) =>
  apiRequest<ReviewView>(`/v1/me/reviews/${encodeURIComponent(reviewId)}`, { method: "PUT", token, body });

export const deleteMyReview = (token: string, reviewId: string) =>
  apiRequest<void>(`/v1/me/reviews/${encodeURIComponent(reviewId)}`, { method: "DELETE", token });

/** PUT adds the helpful vote and DELETE removes it; both are idempotent on the server. */
export const setReviewHelpful = (token: string, reviewId: string, helpful: boolean) =>
  apiRequest<void>(`${reviewPath(reviewId)}/helpful`, { method: helpful ? "PUT" : "DELETE", token });

export const reportReview = (token: string, reviewId: string, body: ReportRequest) =>
  apiRequest<void>(`${reviewPath(reviewId)}/reports`, { method: "POST", token, body });

/** Author appeal on a review held for a report. Allowed once, and only while the hold runs. */
export const appealReview = (token: string, reviewId: string, body: AppealRequest) =>
  apiRequest<void>(`${reviewPath(reviewId)}/appeal`, { method: "POST", token, body });

/** My review for one product, if any. The contract has no product filter, so this walks my pages. */
export async function findMyReview(token: string, productId: string): Promise<ReviewView | undefined> {
  let cursor: string | undefined;
  do {
    const page = await listMyReviews(token, cursor);
    const hit = page.items.find((r) => r.productId === productId);
    if (hit) return hit;
    cursor = page.nextCursor ?? undefined;
  } while (cursor);
  return undefined;
}
