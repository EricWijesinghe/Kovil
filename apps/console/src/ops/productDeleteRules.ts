// Pure rules for admin product deletion and the registered-on-date filter. Mirrors CatalogDtos.TakedownReason.
export const PRODUCT_TAKEDOWN_REASONS = ["FALSE_CLAIM", "MISSING_LABEL", "PROHIBITED_ITEM", "IMAGE_THEFT", "PRICING_ERROR", "OTHER"] as const;
export type ProductTakedownReason = (typeof PRODUCT_TAKEDOWN_REASONS)[number];

/** Server-side memo limit (ProductReviewService.MAX_REASON). */
export const TAKEDOWN_MEMO_MAX = 500;

/** A reason is required; OTHER also needs a memo so the seller gets a concrete explanation. */
export const canSubmitTakedown = (reason: ProductTakedownReason | "", memo: string): boolean => {
  if (reason === "") return false;
  const trimmed = memo.trim();
  if (trimmed.length > TAKEDOWN_MEMO_MAX) return false;
  return reason !== "OTHER" || trimmed.length > 0;
};

const pad = (n: number): string => String(n).padStart(2, "0");

/** Calendar day (YYYY-MM-DD) in the admin's local timezone. */
export const localDay = (date: Date): string => `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;

/** True when an ISO instant falls on the selected local calendar day. */
export const isOnDay = (iso: string, day: string): boolean => localDay(new Date(iso)) === day;
