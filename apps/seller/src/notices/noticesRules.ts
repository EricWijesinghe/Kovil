export interface WarningMeter {
  readonly count: number;
  readonly threshold: number;
  /** 0-100, clamped so the bar never overflows past the threshold. */
  readonly percent: number;
  readonly remaining: number;
}

/** 경고 meter: cumulative warnings against the count that restricts new product exposure. */
export function warningMeter(count: number, threshold: number): WarningMeter {
  const safeThreshold = Math.max(1, threshold);
  const safeCount = Math.max(0, count);
  return {
    count: safeCount,
    threshold: safeThreshold,
    percent: Math.min(100, Math.round((safeCount / safeThreshold) * 100)),
    remaining: Math.max(0, safeThreshold - safeCount),
  };
}

/** Basis points to percent label, e.g. 300 -> "3", 340 -> "3.4". */
export const formatFeeBp = (bp: number): string => String(Number((bp / 100).toFixed(2)));
