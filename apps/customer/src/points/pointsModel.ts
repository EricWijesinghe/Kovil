import type { PointsHistoryItem, PointsKind } from "../api/points";

/** History chips (prototype c-points). */
export const POINTS_FILTERS = ["ALL", "EARNED", "USED", "EXPIRED"] as const;
export type PointsFilter = (typeof POINTS_FILTERS)[number];

/** Earn amounts in P. Mirrors LoyaltyPointsProperties defaults; no API exposes them yet. */
export const EARN_RATES = { review: 100, photoReview: 500, ootd: 1000, comment: 10 } as const;

export function matchesFilter(kind: PointsKind, filter: PointsFilter): boolean {
  switch (filter) {
    case "ALL": return true;
    // Points coming back after a cancel count as earned; review/OOTD points reclaimed after a return count as used.
    case "EARNED": return kind.startsWith("EARN_") || kind === "RESTORE_SPEND";
    case "USED": return kind === "SPEND_CHECKOUT" || kind === "REVERSE_EARN";
    case "EXPIRED": return kind === "EXPIRE";
  }
}

export function filterHistory(items: PointsHistoryItem[], filter: PointsFilter): PointsHistoryItem[] {
  return items.filter((item) => matchesFilter(item.kind, filter));
}

/** i18n key for a history row's label. */
export const historyLabelKey = (kind: PointsKind): string => `points.kind.${kind}`;
