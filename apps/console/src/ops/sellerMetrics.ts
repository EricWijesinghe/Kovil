import type { SellerQualityMetrics } from "../api/ops";

/** Sold-out rate strictly above the limit raises the warning (mirrors SellerPenaltyPolicy). */
export const soldOutOverLimit = (m: Pick<SellerQualityMetrics, "soldOutRatePercent" | "soldOutLimitPercent">): boolean =>
  m.soldOutRatePercent > m.soldOutLimitPercent;

export const formatPercent = (value: number): string => `${value.toFixed(1)}%`;

/** Splits the stored contact into a phone or an email; a value with "@" is an email. */
export const splitContact = (contact: string): { phone: string | null; email: string | null } => {
  const value = contact.trim();
  if (value === "") return { phone: null, email: null };
  if (value.includes("@")) return { phone: null, email: value };
  return { phone: contactHref(value) === null ? null : value, email: null };
};

/** mailto for an address, tel for a phone number, null when there is nothing dialable. */
export const contactHref = (contact: string): string | null => {
  const value = contact.trim();
  if (value === "") return null;
  if (value.includes("@")) return `mailto:${value}`;
  const digits = value.replace(/[^\d+]/g, "");
  return digits.replace(/\+/g, "").length > 0 ? `tel:${digits}` : null;
};
