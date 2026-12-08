import type {
  CreateSellerCouponRequest,
  SellerCoupon,
  SellerCouponIssuance,
  SellerCouponKind,
} from "../../api/sellerCoupons";

export interface CouponFormInput {
  name: string;
  kind: SellerCouponKind;
  amount: string;
  percent: string;
  maxDiscount: string;
  minSpend: string;
  startsOn: string;
  endsOn: string;
  quantity: string;
  issuance: SellerCouponIssuance;
}

export type CouponFormError = "name" | "amount" | "percent" | "maxDiscount" | "period" | "quantity";

export const ISSUANCE_METHODS: readonly SellerCouponIssuance[] = ["DOWNLOAD", "FOLLOW", "CODE"];

const MAX_NAME = 120;
const MAX_PERCENT = 100;
const DAY_MS = 24 * 60 * 60 * 1000;

/** Whole KRW from a text field. Blank is 0; anything that is not a non-negative integer is NaN. */
export function parseKrw(text: string): number {
  const trimmed = text.replace(/,/g, "").trim();
  if (trimmed === "") return 0;
  return /^\d+$/.test(trimmed) ? Number(trimmed) : Number.NaN;
}

/** Start of a day in UTC from a YYYY-MM-DD field, or null. End is the end of that day. */
function dayBoundary(text: string, endOfDay: boolean): string | null {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(text)) return null;
  const ms = Date.parse(`${text}T00:00:00Z`);
  if (Number.isNaN(ms)) return null;
  return new Date(endOfDay ? ms + DAY_MS - 1 : ms).toISOString();
}

/**
 * Validates the create form and returns the request body, or the first field that is wrong.
 * Percentage coupons must carry a maximum discount amount (the cap), per the seller spec.
 */
export function buildCreateRequest(
  f: CouponFormInput,
): { ok: true; body: CreateSellerCouponRequest } | { ok: false; error: CouponFormError } {
  const name = f.name.trim();
  if (name === "" || name.length > MAX_NAME) return { ok: false, error: "name" };
  const startsAt = dayBoundary(f.startsOn, false);
  const endsAt = dayBoundary(f.endsOn, true);
  if (startsAt === null || endsAt === null || Date.parse(endsAt) <= Date.parse(startsAt)) {
    return { ok: false, error: "period" };
  }
  const minSpend = parseKrw(f.minSpend);
  if (Number.isNaN(minSpend)) return { ok: false, error: "amount" };
  const quantity = f.quantity.trim() === "" ? null : parseKrw(f.quantity);
  if (quantity !== null && (Number.isNaN(quantity) || quantity < 1)) return { ok: false, error: "quantity" };

  const base = { name, minSpendKrw: minSpend, startsAt, endsAt, totalQuota: quantity, issuance: f.issuance };
  if (f.kind === "FIXED") {
    const amount = parseKrw(f.amount);
    if (Number.isNaN(amount) || amount < 1) return { ok: false, error: "amount" };
    return { ok: true, body: { ...base, kind: "FIXED", valueKrw: amount, percent: null, capKrw: null } };
  }
  const percent = Number(f.percent.trim());
  if (!Number.isInteger(percent) || percent < 1 || percent > MAX_PERCENT) return { ok: false, error: "percent" };
  const cap = parseKrw(f.maxDiscount);
  if (Number.isNaN(cap) || cap < 1) return { ok: false, error: "maxDiscount" };
  return { ok: true, body: { ...base, kind: "PERCENT", valueKrw: null, percent, capKrw: cap } };
}

/** Discount column text: "₩3,000 off" or "10% off, up to ₩5,000". */
export function discountText(c: SellerCoupon, krw: (n: number) => string): string {
  if (c.kind === "FIXED") return `${krw(c.valueKrw ?? 0)} off`;
  return `${c.percent ?? 0}% off, up to ${krw(c.capKrw ?? 0)}`;
}

/** Display status: an ACTIVE coupon past its end date reads as ended. */
export function displayStatus(c: SellerCoupon, now: Date): "ACTIVE" | "PAUSED" | "STOPPED" | "ENDED" {
  if (c.status === "ACTIVE" && Date.parse(c.endsAt) <= now.getTime()) return "ENDED";
  return c.status;
}

/** Copy for the Stop confirmation modal. The body states that only new issuance stops (S2-11). */
export function stopModalCopy(): { titleKey: string; bodyKey: string; confirmKey: string; cancelKey: string } {
  return {
    titleKey: "sellerCoupons.stop.title",
    bodyKey: "sellerCoupons.stop.body",
    confirmKey: "sellerCoupons.stop.confirm",
    cancelKey: "sellerCoupons.stop.cancel",
  };
}
