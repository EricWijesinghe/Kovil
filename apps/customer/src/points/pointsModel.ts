import type { PointsBalance, PointsHistoryItem, PointsKind } from "../api/points";

export type PointsFilter = "ALL" | "EARNED" | "USED" | "EXPIRED";

/** Earn amounts in P. Mirrors LoyaltyPointsProperties defaults; no API exposes them yet. */
export const EARN_RATES = { review: 100, photoReview: 500, ootd: 1000, comment: 10 } as const;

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

/** "N P expires within 30 days (date)" notice (C-68); null when no open lot ends in the window. */
export function expiringSoonNotice(b: Pick<PointsBalance, "expiringSoonPoints" | "nextExpiryAt">): { points: number; expiresAt: Date } | null {
  if (b.expiringSoonPoints <= 0 || !b.nextExpiryAt) return null;
  return { points: b.expiringSoonPoints, expiresAt: new Date(b.nextExpiryAt) };
}
