/** Sold-out reasons the server accepts (backend SoldOutReasons), in prototype s-soldout order. */
export const SOLD_OUT_REASONS = ["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"] as const;
export type SoldOutReason = (typeof SOLD_OUT_REASONS)[number];

/** Buyer cancel reasons the app sends (customer CancelSheet) plus the server default. */
const BUYER_CANCEL_REASONS = ["CHANGE_OF_MIND", "WRONG_OPTION", "FOUND_BETTER_PRICE", "OTHER", "BUYER_CANCELLED"] as const;

/** i18n key for a buyer cancel reason; unknown codes fall back to "other" instead of showing the raw code. */
export function cancelReasonKey(code: string): string {
  const known = (BUYER_CANCEL_REASONS as readonly string[]).includes(code);
  return `cancels.reason.${known ? code : "OTHER"}`;
}

/** Reject is only allowed once the group has shipped; the seller then cites the tracking number on record (S-24). */
export const canRejectCancel = (request: { readonly shipped: boolean }): boolean => request.shipped;

const TRACKING_PATTERN = /^[A-Za-z0-9-]{4,40}$/;

export const rejectTrackingValid = (trackingNo: string): boolean => TRACKING_PATTERN.test(trackingNo.trim());

/** Rate line under the sold-out radios, e.g. 3.1 of a 10 % limit. Null while the metrics are loading or failed. */
export function soldOutRateLine(
  metrics: { readonly soldOutRatePercent: number; readonly soldOutLimitPercent: number } | undefined,
): { readonly rate: string; readonly limit: string } | null {
  if (metrics === undefined) return null;
  return { rate: metrics.soldOutRatePercent.toFixed(1), limit: String(Math.round(metrics.soldOutLimitPercent)) };
}
