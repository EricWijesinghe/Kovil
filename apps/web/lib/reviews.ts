import { getJson, isApiConfigured } from "./api";

// Contract: packages/api/openapi.yaml schema ReviewSummary (/v1/products/{id}/review-summary).
export type FitCounts = { small: number; trueToSize: number; large: number };
export type ReviewSummary = { averageRating: number | null; count: number; fit: FitCounts };

const isRecord = (value: unknown): value is Record<string, unknown> =>
  typeof value === "object" && value !== null && !Array.isArray(value);

const count = (value: unknown): number => (typeof value === "number" && Number.isFinite(value) ? value : 0);

/** Pure: validates the untrusted payload; returns null when the shape is wrong. */
export function toReviewSummary(raw: unknown): ReviewSummary | null {
  if (!isRecord(raw) || !isRecord(raw.fit)) return null;
  const rating = raw.averageRating;
  const averageRating = typeof rating === "number" && Number.isFinite(rating) ? rating : null;
  return {
    averageRating,
    count: count(raw.count),
    fit: { small: count(raw.fit.small), trueToSize: count(raw.fit.trueToSize), large: count(raw.fit.large) },
  };
}

// Reviews are optional on the product page: no API origin or a failed lookup hides the section.
export async function getReviewSummary(productId: string): Promise<ReviewSummary | null> {
  if (!isApiConfigured()) return null;
  const raw = await getJson<unknown>(`/v1/products/${encodeURIComponent(productId)}/review-summary`);
  return raw === null ? null : toReviewSummary(raw);
}
