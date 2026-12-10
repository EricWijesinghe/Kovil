import type { PointsHistoryItem, PointsKind } from "../api/points";

export type PointsFilter = "ALL" | "EARNED" | "USED" | "RECOVERED" | "EXPIRED";

/** Earn amounts in P. Mirrors LoyaltyPointsProperties defaults; no API exposes them yet. */
export const EARN_RATES = { review: 100, photoReview: 500, ootd: 1000, comment: 10 } as const;

export function matchesFilter(kind: PointsKind, filter: PointsFilter): boolean {
  switch (filter) {
    case "ALL": return true;
    case "EARNED": return kind.startsWith("EARN_");
    case "USED": return kind === "SPEND_CHECKOUT";
    case "RECOVERED": return kind === "REVERSE_EARN" || kind === "RESTORE_SPEND";
    case "EXPIRED": return kind === "EXPIRE";
  }
}

export function filterHistory(items: PointsHistoryItem[], filter: PointsFilter): PointsHistoryItem[] {
  return items.filter((item) => matchesFilter(item.kind, filter));
}
