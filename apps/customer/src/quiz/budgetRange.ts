/** Two-thumb budget slider math (prototype c-quiz-4 "Drag to set a range."). Values are whole KRW. */
export const BUDGET_MIN_KRW = 10_000;
export const BUDGET_MAX_KRW = 300_000;
export const BUDGET_STEP_KRW = 10_000;
/** Starting range shown before the member drags (prototype ₩30,000 – ₩90,000). */
export const DEFAULT_BUDGET = { minKrw: 30_000, maxKrw: 90_000 } as const;

export interface BudgetRange {
  minKrw: number;
  maxKrw: number;
}

const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));

/** KRW value under x on a track `width` wide, snapped to the step. */
export function valueAt(x: number, width: number): number {
  const ratio = width > 0 ? clamp(x / width, 0, 1) : 0;
  const raw = BUDGET_MIN_KRW + ratio * (BUDGET_MAX_KRW - BUDGET_MIN_KRW);
  return clamp(Math.round(raw / BUDGET_STEP_KRW) * BUDGET_STEP_KRW, BUDGET_MIN_KRW, BUDGET_MAX_KRW);
}

/** Fraction 0..1 of the track for a value. */
export const positionOf = (krw: number): number =>
  clamp((krw - BUDGET_MIN_KRW) / (BUDGET_MAX_KRW - BUDGET_MIN_KRW), 0, 1);

/** Moves one thumb; the two stay at least one step apart. Returns a new range. */
export function moveThumb(range: BudgetRange, thumb: "min" | "max", krw: number): BudgetRange {
  if (thumb === "min") return { ...range, minKrw: Math.min(krw, range.maxKrw - BUDGET_STEP_KRW) };
  return { ...range, maxKrw: Math.max(krw, range.minKrw + BUDGET_STEP_KRW) };
}
