import type { WalletCoupon } from "../api/coupons";

const DAY_MS = 86_400_000;
/** Coupons expiring within this many days get the pink D-n chip. */
export const EXPIRY_CHIP_MAX_DAYS = 3;

export type WalletTab = "ALL" | "KOVIL" | "STORE";

/** Wallet tab filter: Kovil tab is platform-funded, Store tab is seller-funded. */
export function filterWallet(coupons: WalletCoupon[], tab: WalletTab): WalletCoupon[] {
  if (tab === "ALL") return coupons;
  const funding = tab === "KOVIL" ? "PLATFORM" : "SELLER";
  return coupons.filter((c) => c.funding === funding);
}

/** Coupons a buyer can pick at checkout: live now, not paused, not past expiry. */
export function usableCoupons(coupons: WalletCoupon[], now: Date): WalletCoupon[] {
  return coupons.filter((c) => c.status === "ACTIVE" && new Date(c.endsAt).getTime() > now.getTime());
}

export type WalletState = "AVAILABLE" | "USED" | "EXPIRED";
export const WALLET_STATES: WalletState[] = ["AVAILABLE", "USED", "EXPIRED"];

/** State chips (prototype c-coupons): available = not used, not expired, and still before its end date. */
export function filterByState(coupons: WalletCoupon[], state: WalletState, now: Date): WalletCoupon[] {
  if (state === "USED") return coupons.filter((c) => c.status === "USED");
  if (state === "EXPIRED") return coupons.filter((c) => c.status === "EXPIRED");
  return coupons.filter((c) => c.status !== "USED" && c.status !== "EXPIRED" && new Date(c.endsAt).getTime() > now.getTime());
}

const CLAIM_ERROR_KEYS = new Set(["COUPON_INVALID", "COUPON_NOT_APPLICABLE"]);

/** i18n key for a failed claim. Codes without their own copy get the generic message, never a raw code. */
export function claimErrorKey(code: string | undefined): string {
  return code && CLAIM_ERROR_KEYS.has(code) ? `promo.errors.${code}` : "promo.errors.GENERIC";
}

/**
 * Toggles a coupon in the selection. Picking a coupon replaces any already selected coupon with
 * the same funding (one platform and one seller coupon per order, matching the server rule).
 */
export function toggleCoupon(selected: string[], coupon: WalletCoupon, all: WalletCoupon[]): string[] {
  if (selected.includes(coupon.id)) return selected.filter((id) => id !== coupon.id);
  const sameFunding = (id: string) => all.find((c) => c.id === id)?.funding === coupon.funding;
  return [...selected.filter((id) => !sameFunding(id)), coupon.id];
}

/** KRW a coupon takes off an items subtotal. Zero below its minimum spend; percent is capped. */
export function couponDiscountKrw(c: WalletCoupon, itemsKrw: number): number {
  if (itemsKrw < c.minSpendKrw) return 0;
  const raw = c.kind === "FIXED" ? (c.valueKrw ?? 0) : Math.floor((itemsKrw * (c.percent ?? 0)) / 100);
  const capped = c.capKrw == null ? raw : Math.min(raw, c.capKrw);
  return Math.max(0, Math.min(capped, itemsKrw));
}

/**
 * Best combo: the largest-discount coupon per funding (one platform, one seller). Ties keep the
 * earlier coupon in the list. Returns ids in fixed order: platform first, then seller.
 */
export function pickBestCombo(coupons: WalletCoupon[], itemsKrw: number): string[] {
  const best = (funding: WalletCoupon["funding"]) => {
    let pick: WalletCoupon | undefined;
    let pickKrw = 0;
    for (const c of coupons) {
      if (c.funding !== funding) continue;
      const krw = couponDiscountKrw(c, itemsKrw);
      if (krw > pickKrw) {
        pick = c;
        pickKrw = krw;
      }
    }
    return pick ? [pick.id] : [];
  };
  return [...best("PLATFORM"), ...best("SELLER")];
}

export interface DiscountSplit {
  sellerKrw: number;
  platformKrw: number;
  pointsKrw: number;
}

export interface DiscountLine {
  key: "seller" | "platform" | "points";
  krw: number;
}

/** Checkout discount rows in fixed order (store coupon, Kovil coupon, points); zero rows are dropped. */
export function discountLines(split: DiscountSplit): DiscountLine[] {
  const rows: DiscountLine[] = [
    { key: "seller", krw: split.sellerKrw },
    { key: "platform", krw: split.platformKrw },
    { key: "points", krw: split.pointsKrw },
  ];
  return rows.filter((r) => r.krw > 0);
}

/** Whole days until a coupon ends, rounded up (D-3 means three days or less, at least one). */
export function daysUntilExpiry(endsAt: string, now: Date): number {
  return Math.ceil((new Date(endsAt).getTime() - now.getTime()) / DAY_MS);
}

/** D-n chip value for coupons expiring within the window; null otherwise (including already expired). */
export function expiryChipDays(endsAt: string, now: Date): number | null {
  const days = daysUntilExpiry(endsAt, now);
  return days >= 1 && days <= EXPIRY_CHIP_MAX_DAYS ? days : null;
}

/** Window for the wallet "expiring soon" notice. */
export const EXPIRING_WINDOW_DAYS = 7;

/** Usable coupons that end within the window, soonest first. */
export function expiringSoon(coupons: WalletCoupon[], now: Date, windowDays = EXPIRING_WINDOW_DAYS): WalletCoupon[] {
  const horizon = now.getTime() + windowDays * 24 * 60 * 60 * 1000;
  return usableCoupons(coupons, now)
    .filter((c) => new Date(c.endsAt).getTime() <= horizon)
    .sort((a, b) => new Date(a.endsAt).getTime() - new Date(b.endsAt).getTime());
}

