import type { TrackingAnomalyType } from "../api/types";

const MS_PER_HOUR = 3_600_000;

/** Hours since the rule's reference instant, rounded down; null when the row has no instant. */
export const elapsedHours = (since: string | null, now: number): number | null => {
  if (since === null) return null;
  const start = Date.parse(since);
  if (Number.isNaN(start)) return null;
  return Math.max(0, Math.floor((now - start) / MS_PER_HOUR));
};

/** Dashboard summary split: "missing · uncollected · other", where other covers delivered-without-pickup and duplicates. */
export const anomalyBreakdown = (counts: Partial<Record<TrackingAnomalyType, number>>) => {
  const missing = counts.MISSING_ENTRY ?? 0;
  const uncollected = counts.NOT_COLLECTED_48H ?? 0;
  const other = (counts.DELIVERED_NO_COLLECTION ?? 0) + (counts.DUPLICATE_TRACKING ?? 0);
  return { total: missing + uncollected + other, missing, uncollected, other };
};
