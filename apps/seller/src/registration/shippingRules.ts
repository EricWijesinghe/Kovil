import { parseWholeNumber } from "../productRules";

/** Per-product shipping on step 1 (prototype s-reg-1 발송 기한 / 배송비). Mirrors ProductShippingOptions. */
export interface ShippingOptions {
  readonly shipDueDays: number | null;
  readonly shippingFeeKrw: number | null;
}

/** "" keeps the store default (2 business days unless the store says otherwise); the rest only extend it. */
export const SHIP_DUE_CHOICES = ["", "3", "4", "5", "6", "7"] as const;

export type ShippingMode = "store" | "free" | "custom";
export const SHIPPING_MODES: readonly ShippingMode[] = ["store", "free", "custom"];

export const SHIPPING_FEE_MAX = 100_000;
const FEE_UNIT = 10;

export interface RegShipping {
  readonly shipDueDays: string;
  readonly shippingMode: ShippingMode;
  /** Raw input, used only in custom mode. */
  readonly shippingFeeKrw: string;
}

export const EMPTY_SHIPPING: RegShipping = { shipDueDays: "", shippingMode: "store", shippingFeeKrw: "" };

/** Custom fee must be a whole KRW amount in 10-won steps up to 100,000. */
export function shippingProblem(s: RegShipping): "fee" | null {
  if (s.shippingMode !== "custom") return null;
  const fee = parseWholeNumber(s.shippingFeeKrw);
  return fee === null || fee > SHIPPING_FEE_MAX || fee % FEE_UNIT !== 0 ? "fee" : null;
}

/** Request body part; nulls mean the store default. Call only when shippingProblem is null. */
export function shippingBody(s: RegShipping): ShippingOptions {
  const days = s.shipDueDays === "" ? null : Number(s.shipDueDays);
  if (s.shippingMode === "free") return { shipDueDays: days, shippingFeeKrw: 0 };
  if (s.shippingMode === "custom") return { shipDueDays: days, shippingFeeKrw: parseWholeNumber(s.shippingFeeKrw) };
  return { shipDueDays: days, shippingFeeKrw: null };
}

/** Form state back from a saved product (reopening a draft). */
export function shippingFromOptions(o: ShippingOptions | null | undefined): RegShipping {
  if (!o) return EMPTY_SHIPPING;
  const shipDueDays = o.shipDueDays === null ? "" : String(o.shipDueDays);
  if (o.shippingFeeKrw === null) return { shipDueDays, shippingMode: "store", shippingFeeKrw: "" };
  if (o.shippingFeeKrw === 0) return { shipDueDays, shippingMode: "free", shippingFeeKrw: "" };
  return { shipDueDays, shippingMode: "custom", shippingFeeKrw: String(o.shippingFeeKrw) };
}
