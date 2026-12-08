/** Smallest redemption in points; the server enforces the same floor (min-use-points). */
export const MIN_USE_POINTS = 1000;

/** Points may cover at most this share of an order total (server cap, 50%). */
export const MAX_SPEND_SHARE = 0.5;

export type RedeemError = "BELOW_MIN" | "ABOVE_CAP" | "INSUFFICIENT";

/** Largest redeemable amount: the balance, capped at the spend share of the items total. */
export function maxRedeemable(balance: number, itemsKrw: number): number {
  return Math.max(0, Math.min(balance, Math.floor(itemsKrw * MAX_SPEND_SHARE)));
}

/** Typed points in whole P: digits only, so every value is a 1P step. Empty input is 0. */
export function parsePoints(raw: string): number {
  const digits = raw.replace(/\D/g, "");
  return digits === "" ? 0 : Number(digits);
}

/** The rule a typed amount breaks, or null when it can be redeemed. Zero means none entered. */
export function redeemError(points: number, balance: number, itemsKrw: number): RedeemError | null {
  if (points === 0) return null;
  if (points < MIN_USE_POINTS) return "BELOW_MIN";
  if (points > balance) return "INSUFFICIENT";
  if (points > maxRedeemable(balance, itemsKrw)) return "ABOVE_CAP";
  return null;
}
