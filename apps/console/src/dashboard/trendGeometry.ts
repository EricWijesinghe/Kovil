/** Series drawn on the console home trend chart. Order is the legend order. */
export const TREND_SERIES = ["delayedReplyChats", "helpRequests", "reportedPosts", "sellerApplications"] as const;
export type TrendKey = (typeof TREND_SERIES)[number];

export interface TrendPoint {
  date: string;
  delayedReplyChats: number;
  helpRequests: number;
  reportedPosts: number;
  sellerApplications: number;
}

/** Largest value across every series; at least 1 so an all-zero chart still has a scale. */
export const trendMax = (trend: readonly TrendPoint[]): number =>
  Math.max(1, ...trend.flatMap((p) => TREND_SERIES.map((k) => p[k])));

/**
 * SVG `points` for one series. X spreads evenly across the width, Y is inverted (0 at the bottom),
 * and `pad` keeps strokes inside the viewBox.
 */
export function seriesPoints(values: readonly number[], max: number, width: number, height: number, pad: number): string {
  const steps = Math.max(1, values.length - 1);
  const innerW = width - 2 * pad;
  const innerH = height - 2 * pad;
  return values
    .map((v, i) => {
      const x = pad + (i / steps) * innerW;
      const y = pad + innerH - (Math.min(v, max) / max) * innerH;
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(" ");
}
