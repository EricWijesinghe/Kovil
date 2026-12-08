import type { RecoSettings } from "../api/reco";

export const WEIGHT_KEYS = ["wPreference", "wSeason", "wNewest", "wPopularity"] as const;
export type WeightKey = (typeof WEIGHT_KEYS)[number];

/** Sum of the four weights, rounded to three decimals so float noise does not block a valid save. */
export const weightSum = (s: Pick<RecoSettings, WeightKey>): number =>
  Math.round(WEIGHT_KEYS.reduce((acc, k) => acc + s[k], 0) * 1000) / 1000;

export type RecoError = "weights" | "range";

/** Weights must each sit in 0..1 and total exactly 1.000; ratios and counts use the server ranges. */
export const validateReco = (s: RecoSettings): RecoError | null => {
  const inUnit = (v: number) => Number.isFinite(v) && v >= 0 && v <= 1;
  if (!WEIGHT_KEYS.every((k) => inUnit(s[k]))) return "weights";
  if (weightSum(s) !== 1) return "weights";
  if (!inUnit(s.exploreRatio) || !inUnit(s.popularityCapPct) || s.popularityCapPct < 0.5) return "range";
  if (!Number.isInteger(s.newProductDays) || s.newProductDays < 1 || s.newProductDays > 30) return "range";
  if (!Number.isInteger(s.sameSellerConsecutive) || s.sameSellerConsecutive < 1 || s.sameSellerConsecutive > 5) return "range";
  return null;
};
