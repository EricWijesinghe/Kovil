import type { CouponAudience, CouponKind, CouponView, CreateCouponRequest } from "../api/promo";

/** Raw form state: every field is a string as typed, parsed by {@link toCreateRequest}. */
export interface CouponForm {
  name: string;
  code: string;
  /** 대상. Admin coupons are always KOVIL-funded; SELLER scopes them to one seller's products. */
  audience: CouponAudience;
  sellerUserId: string;
  kind: CouponKind;
  value: string;
  percent: string;
  cap: string;
  minSpend: string;
  startsAt: string;
  endsAt: string;
  perUserLimit: string;
  totalQuota: string;
}

const MAX_PERCENT = 100;
const CODE_PATTERN = /^[A-Z0-9-]{4,32}$/;

/** Field-level problems as i18n-free keys; the screen maps them to text. Empty when valid. */
export function validateCouponForm(f: CouponForm): string[] {
  const errors: string[] = [];
  if (f.name.trim() === "" || f.name.trim().length > 120) errors.push("name");
  if (f.code.trim() !== "" && !CODE_PATTERN.test(f.code.trim().toUpperCase())) errors.push("code");
  if (f.audience === "SELLER" && !isPositiveInt(f.sellerUserId)) errors.push("sellerUserId");
  if (f.kind === "FIXED" && !isPositiveInt(f.value)) errors.push("value");
  if (f.kind === "PERCENT" && !(isPositiveInt(f.percent) && Number(f.percent) <= MAX_PERCENT)) errors.push("percent");
  if (f.kind === "PERCENT" && !isPositiveInt(f.cap)) errors.push("cap");
  if (f.minSpend.trim() !== "" && !isNonNegativeInt(f.minSpend)) errors.push("minSpend");
  if (!(f.startsAt && f.endsAt && new Date(f.endsAt) > new Date(f.startsAt))) errors.push("dates");
  if (f.perUserLimit.trim() !== "" && !isPositiveInt(f.perUserLimit)) errors.push("perUserLimit");
  if (f.totalQuota.trim() !== "" && !isPositiveInt(f.totalQuota)) errors.push("totalQuota");
  return errors;
}

const MS_PER_DAY = 86_400_000;

/** Relative validity (A-11 "issued + 30 days"): end = start + days, as a datetime-local value. */
export function endsAtFromStart(startsAt: string, days: number): string {
  const start = new Date(startsAt);
  if (Number.isNaN(start.getTime())) return "";
  const end = new Date(start.getTime() + days * MS_PER_DAY);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${end.getFullYear()}-${pad(end.getMonth() + 1)}-${pad(end.getDate())}T${pad(end.getHours())}:${pad(end.getMinutes())}`;
}

/** Converts a validated form to the API body. Blank optional fields are omitted, not sent as 0. */
export function toCreateRequest(f: CouponForm): CreateCouponRequest {
  const body: CreateCouponRequest = {
    name: f.name.trim(),
    funding: "PLATFORM",
    audience: f.audience,
    kind: f.kind,
    startsAt: new Date(f.startsAt).toISOString(),
    endsAt: new Date(f.endsAt).toISOString(),
  };
  if (f.code.trim() !== "") body.code = f.code.trim().toUpperCase();
  if (f.audience === "SELLER") body.sellerUserId = Number(f.sellerUserId);
  if (f.kind === "FIXED") body.valueKrw = Number(f.value);
  if (f.kind === "PERCENT") body.percent = Number(f.percent);
  if (f.kind === "PERCENT") body.capKrw = Number(f.cap);
  if (f.minSpend.trim() !== "") body.minSpendKrw = Number(f.minSpend);
  if (f.perUserLimit.trim() !== "") body.perUserLimit = Number(f.perUserLimit);
  if (f.totalQuota.trim() !== "") body.totalQuota = Number(f.totalQuota);
  return body;
}

/** Prototype 발급·사용 현황 사용 cell: "1,477 (18%)"; the share is omitted when nothing was issued. */
export function usageLine(used: number, issued: number): string {
  const count = used.toLocaleString("en-US");
  return issued > 0 ? `${count} (${Math.round((used / issued) * 100)}%)` : count;
}

/** Parses "1, 2,3" into user ids. Returns null when any token is not a positive integer. */
export function parseUserIds(raw: string): number[] | null {
  const tokens = raw.split(/[\s,]+/).filter((t) => t !== "");
  if (tokens.length === 0 || !tokens.every(isPositiveInt)) return null;
  return [...new Set(tokens.map(Number))];
}

function isPositiveInt(s: string): boolean {
  return /^\d+$/.test(s.trim()) && Number(s) > 0;
}

function isNonNegativeInt(s: string): boolean {
  return /^\d+$/.test(s.trim());
}

/** Stop is offered only for seller-funded coupons that are not already stopped (ADM-15). */
export const canStopCoupon = (coupon: Pick<CouponView, "funding" | "status">): boolean =>
  coupon.funding === "SELLER" && coupon.status !== "STOPPED";

/** Seller coupons above this percentage get a red marker and are reviewed first (A2-06). */
export const HIGH_DISCOUNT_PERCENT = 70;

/** True when a percentage coupon discounts strictly more than the review threshold. Fixed amounts have no rate. */
export function isHighDiscount(kind: CouponKind, percent: number | null): boolean {
  return kind === "PERCENT" && percent !== null && percent > HIGH_DISCOUNT_PERCENT;
}
