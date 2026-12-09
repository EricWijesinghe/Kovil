import type { RecoWeightsView } from "../api/reco";

export type RecoForm = RecoWeightsView;
export type WeightKey = "preference" | "season" | "recency" | "popularity";

export const WEIGHT_KEYS: readonly WeightKey[] = ["preference", "season", "recency", "popularity"];
export const SUM_TOLERANCE = 0.001;
export const EXPLORE_RANGE = { min: 2, max: 20 } as const;
export const EXPOSURE_RANGE = { min: 1, max: 30 } as const;
export const WEIGHT_STEP = 0.01;
const UNITS = 100;

/** Mirrors the server defaults (V10220__reco_weights.sql). */
export const DEFAULT_RECO: RecoForm = {
  preference: 0.4,
  season: 0.2,
  recency: 0.2,
  popularity: 0.2,
  exploreEvery: 5,
  newExposureDays: 7,
};

export const weightSum = (f: RecoForm): number => WEIGHT_KEYS.reduce((sum, k) => sum + f[k], 0);

/** Problem keys; empty when valid. The screen maps them to text. */
export function validateRecoForm(f: RecoForm): string[] {
  const errors: string[] = [];
  if (WEIGHT_KEYS.some((k) => !(f[k] >= 0 && f[k] <= 1))) errors.push("weight");
  if (Math.abs(weightSum(f) - 1) >= SUM_TOLERANCE) errors.push("sum");
  if (!isIntIn(f.exploreEvery, EXPLORE_RANGE)) errors.push("exploreEvery");
  if (!isIntIn(f.newExposureDays, EXPOSURE_RANGE)) errors.push("newExposureDays");
  return errors;
}

export const isIntIn = (n: number, r: { min: number; max: number }): boolean =>
  Number.isInteger(n) && n >= r.min && n <= r.max;

/**
 * Returns a new form with one weight set to `value` (0..1, 2 decimals). The other three weights
 * are rescaled in hundredths so the four still sum to exactly 1.00; leftover hundredths go to the
 * first remaining keys so the sum never drifts.
 */
export function setWeight(f: RecoForm, key: WeightKey, value: number): RecoForm {
  const target = Math.min(UNITS, Math.max(0, Math.round(value * UNITS)));
  const others = WEIGHT_KEYS.filter((k) => k !== key);
  const rest = UNITS - target;
  const current = others.map((k) => Math.round(f[k] * UNITS));
  const total = current.reduce((sum, u) => sum + u, 0);
  const shares =
    total > 0
      ? current.map((u) => Math.floor((u * rest) / total))
      : others.map(() => Math.floor(rest / others.length));
  let leftover = rest - shares.reduce((sum, u) => sum + u, 0);
  for (let i = 0; leftover > 0; i = (i + 1) % shares.length, leftover -= 1) {
    shares[i] = (shares[i] ?? 0) + 1;
  }
  const next: RecoForm = { ...f, [key]: target / UNITS };
  others.forEach((k, i) => {
    next[k] = (shares[i] ?? 0) / UNITS;
  });
  return next;
}

/** Dirty check against the saved copy, so Save is only enabled after a real change. */
export const isSameReco = (a: RecoForm, b: RecoForm): boolean =>
  WEIGHT_KEYS.every((k) => a[k] === b[k]) &&
  a.exploreEvery === b.exploreEvery &&
  a.newExposureDays === b.newExposureDays;
