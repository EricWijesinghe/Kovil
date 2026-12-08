import type { CreateSellerCouponRequest, SellerDiscountKind, SellerIssuanceMethod } from "../../../api/sellerCoupons";

/** Raw form state; every field is a string as typed until {@link toCreateRequest} parses it. */
export interface SellerCouponForm {
  name: string;
  kind: SellerDiscountKind;
  amount: string;
  maxDiscount: string;
  minOrder: string;
  startsAt: string;
  endsAt: string;
  quantity: string;
  productIds: string;
  issuance: SellerIssuanceMethod | null;
}

export const MAX_PERCENT = 100;
/** Sample cart total for the consumer preview; the server applies the real rule at checkout. */
export const PREVIEW_ORDER_KRW = 50_000;
export const ISSUANCE_METHODS: readonly SellerIssuanceMethod[] = ["CLAIM", "CODE", "AUTO"];

const isPositiveInt = (s: string): boolean => /^\d+$/.test(s.trim()) && Number(s) > 0;
const isNonNegativeInt = (s: string): boolean => /^\d+$/.test(s.trim());
const blank = (s: string): boolean => s.trim() === "";

/** Field-level problems as keys; the screen maps them to text. Empty when valid. */
export function validateSellerCoupon(f: SellerCouponForm, now: Date): string[] {
  const errors: string[] = [];
  if (blank(f.name) || f.name.trim().length > 120) errors.push("name");
  if (f.kind === "FIXED" && !isPositiveInt(f.amount)) errors.push("amount");
  if (f.kind === "PERCENT" && !(isPositiveInt(f.amount) && Number(f.amount) <= MAX_PERCENT)) errors.push("amount");
  if (f.kind === "PERCENT" && !isPositiveInt(f.maxDiscount)) errors.push("maxDiscount");
  if (!blank(f.minOrder) && !isNonNegativeInt(f.minOrder)) errors.push("minOrder");
  const start = Date.parse(f.startsAt);
  const end = Date.parse(f.endsAt);
  if (Number.isNaN(start) || Number.isNaN(end) || end <= start || end <= now.getTime()) errors.push("period");
  if (!blank(f.quantity) && !isPositiveInt(f.quantity)) errors.push("quantity");
  if (!blank(f.productIds) && parseIds(f.productIds) === null) errors.push("productIds");
  if (f.issuance === null) errors.push("issuance");
  return errors;
}

/** Parses "101, 102" into product ids. Null when any token is not a positive integer; blank gives []. */
export function parseIds(raw: string): string[] | null {
  const tokens = raw.split(/[\s,]+/).filter((t) => t !== "");
  if (!tokens.every(isPositiveInt)) return null;
  return [...new Set(tokens)];
}

/** Converts a validated form to the API body. Blank optional fields are omitted, never sent as 0. */
export function toCreateRequest(f: SellerCouponForm): CreateSellerCouponRequest {
  const body: CreateSellerCouponRequest = {
    name: f.name.trim(),
    kind: f.kind,
    minOrderKrw: blank(f.minOrder) ? 0 : Number(f.minOrder),
    startsAt: new Date(f.startsAt).toISOString(),
    endsAt: new Date(f.endsAt).toISOString(),
    issuance: f.issuance ?? "CLAIM",
  };
  if (f.kind === "FIXED") body.valueKrw = Number(f.amount);
  if (f.kind === "PERCENT") {
    body.percent = Number(f.amount);
    body.maxDiscountKrw = Number(f.maxDiscount);
  }
  if (!blank(f.quantity)) body.totalQuota = Number(f.quantity);
  const productIds = parseIds(f.productIds);
  if (productIds !== null && productIds.length > 0) body.productIds = productIds;
  return body;
}

/** Discount for an order of `orderKrw` under the form's rule, clipped to the order total. */
export function discountForOrderKrw(f: SellerCouponForm, orderKrw: number): number {
  if (!isPositiveInt(f.amount)) return 0;
  const amount = Number(f.amount);
  if (orderKrw < (blank(f.minOrder) ? 0 : Number(f.minOrder))) return 0;
  if (f.kind === "FIXED") return Math.min(amount, orderKrw);
  const raw = Math.floor((orderKrw * amount) / 100);
  return isPositiveInt(f.maxDiscount) ? Math.min(raw, Number(f.maxDiscount)) : raw;
}
