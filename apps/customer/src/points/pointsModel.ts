import type { PointsHistoryItem, PointsKind } from "../api/points";

export type PointsFilter = "ALL" | "EARNED" | "USED" | "EXPIRED";

/**
 * Fixed earn amounts in P (points policy defaults; no API exposes them yet). Review points are not
 * fixed: they follow the paid amount, see reviewPointsRule.ts (관-02).
 */
export const EARN_RATES = { ootd: 1000, comment: 10 } as const;

export function matchesFilter(kind: PointsKind, filter: PointsFilter): boolean {
  switch (filter) {
    case "ALL": return true;
    case "EARNED": return kind.startsWith("EARN_");
    case "USED": return kind === "SPEND_CHECKOUT";
    case "EXPIRED": return kind === "EXPIRE";
  }
}

export function filterHistory(items: PointsHistoryItem[], filter: PointsFilter): PointsHistoryItem[] {
  return items.filter((item) => matchesFilter(item.kind, filter));
}
