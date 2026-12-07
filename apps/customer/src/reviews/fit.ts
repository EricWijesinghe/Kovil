import type { FitSize, ReviewSummary } from "../api/reviewTypes";

export type FitShares = Record<FitSize, number>;

/** Percent per fit bucket, rounded so the three always sum to 100 (largest remainder). All zero when there are no reviews. */
export function fitShares(fit: ReviewSummary["fit"]): FitShares {
  const counts = [fit.small, fit.trueToSize, fit.large];
  const total = counts.reduce((a, b) => a + b, 0);
  if (total === 0) return { SMALL: 0, TRUE_TO_SIZE: 0, LARGE: 0 };
  const exact = counts.map((c) => (c * 100) / total);
  const floors = exact.map(Math.floor);
  const spare = 100 - floors.reduce((a, b) => a + b, 0);
  const byRemainder = exact
    .map((v, i) => ({ i, rem: v - Math.floor(v) }))
    .sort((a, b) => b.rem - a.rem)
    .slice(0, spare)
    .map((x) => x.i);
  const pct = floors.map((f, i) => f + (byRemainder.includes(i) ? 1 : 0));
  return { SMALL: pct[0] ?? 0, TRUE_TO_SIZE: pct[1] ?? 0, LARGE: pct[2] ?? 0 };
}
