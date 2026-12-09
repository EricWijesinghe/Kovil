import type { ProductStatus, SellerVariant } from "./productApi";

/** Mirrors PeriodDiscountRules (backend): percent 1..90, endsAt after startsAt and in the future. */
export const DISCOUNT_MIN_PERCENT = 1;
export const DISCOUNT_MAX_PERCENT = 90;

export type DiscountProblem = "percent" | "period" | "ended";

/** Parses a whole number from an input; anything else (blank, decimal, negative, NaN) is null. */
export function parseWholeNumber(raw: string): number | null {
  const trimmed = raw.trim();
  if (!/^\d+$/.test(trimmed)) return null;
  const value = Number(trimmed);
  return Number.isSafeInteger(value) ? value : null;
}

/** Whole KRW off `prePriceKrw` at `percent`, rounded down, same as the backend percentOff. */
export function discountedPriceKrw(prePriceKrw: number, percent: number): number {
  return prePriceKrw - Math.floor((prePriceKrw * percent) / 100);
}

/** Returns the first rule the discount breaks, or null when it can be submitted. */
export function discountProblem(input: { readonly percent: number; readonly startsAt: Date; readonly endsAt: Date; readonly now: Date }): DiscountProblem | null {
  const { percent, startsAt, endsAt, now } = input;
  if (!Number.isInteger(percent) || percent < DISCOUNT_MIN_PERCENT || percent > DISCOUNT_MAX_PERCENT) return "percent";
  if (Number.isNaN(startsAt.getTime()) || Number.isNaN(endsAt.getTime()) || endsAt.getTime() <= startsAt.getTime()) return "period";
  if (endsAt.getTime() <= now.getTime()) return "ended";
  return null;
}

/** Converts a `datetime-local` value (local wall time) to a Date, or null when it is blank or malformed. */
export function localDateTime(value: string): Date | null {
  if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(value)) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : date;
}

/** Only the variants whose stock differs from the saved value; the stock PATCH carries just these. */
export function changedStock(
  saved: readonly SellerVariant[],
  draft: Readonly<Record<string, number>>,
): readonly { readonly id: string; readonly stock: number }[] {
  return saved.filter((v) => draft[v.id] !== undefined && draft[v.id] !== v.stock).map((v) => ({ id: v.id, stock: draft[v.id]! }));
}

export function totalStock(variants: readonly SellerVariant[]): number {
  return variants.reduce((sum, v) => sum + v.stock, 0);
}

export interface ProductTab {
  readonly key: "ALL" | "LIVE" | "PAUSED" | "TAKEN_DOWN";
  readonly status: ProductStatus | null;
}

/** Prototype list tabs that map onto a real status. 품절 (sold out) is derived from stock, not a status, so it has no tab. */
export const PRODUCT_TABS: readonly ProductTab[] = [
  { key: "ALL", status: null },
  { key: "LIVE", status: "LIVE" },
  { key: "PAUSED", status: "PAUSED" },
  { key: "TAKEN_DOWN", status: "TAKEN_DOWN" },
];

/** Count for a tab: ALL sums every status the seller has, others read their own status. */
export function tabCount(tab: ProductTab, counts: Readonly<Partial<Record<ProductStatus, number>>>): number {
  if (tab.status !== null) return counts[tab.status] ?? 0;
  return Object.values(counts).reduce((sum, n) => sum + (n ?? 0), 0);
}

/** Local month/day (M/D) for a server instant, for the compact list columns. */
export function shortDate(iso: string): string {
  const d = new Date(iso);
  return `${d.getMonth() + 1}/${d.getDate()}`;
}

/** Admin takedown codes from CatalogDtos.TakedownReason, mapped to the i18n key suffix. */
export function takedownReasonKey(code: string | null): string {
  switch (code) {
    case "FALSE_CLAIM":
    case "MISSING_LABEL":
    case "PROHIBITED_ITEM":
    case "IMAGE_THEFT":
    case "PRICING_ERROR":
      return code;
    default:
      return "OTHER";
  }
}
