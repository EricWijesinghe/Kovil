import type { SellerQualityMetrics } from "../api/ops";

/** Sold-out rate strictly above the limit raises the warning (mirrors SellerPenaltyPolicy). */
export const soldOutOverLimit = (m: Pick<SellerQualityMetrics, "soldOutRatePercent" | "soldOutLimitPercent">): boolean =>
  m.soldOutRatePercent > m.soldOutLimitPercent;

export const formatPercent = (value: number): string => `${value.toFixed(1)}%`;

/** mailto for an address, tel for a phone number, null when there is nothing dialable. */
export const contactHref = (contact: string): string | null => {
  const value = contact.trim();
  if (value === "") return null;
  if (value.includes("@")) return `mailto:${value}`;
  const digits = value.replace(/[^\d+]/g, "");
  return digits.replace(/\+/g, "").length > 0 ? `tel:${digits}` : null;
};
