import type { ApiClient } from "./client";

/** Mirrors LoyaltyDtos.PolicyView. Values are read-only here; they come from kovil.loyalty.points config. */
export interface PointPolicy {
  minUsePoints: number;
  reviewTextPoints: number;
  reviewPhotoPoints: number;
  reviewMinChars: number;
  ootdPoints: number;
  commentPoints: number;
  commentDailyMax: number;
  reclaimWindowDays: number;
  expiryMonths: number;
}

/** Mirrors LoyaltyDtos.PointsSummary (lifetime totals, points). */
export interface PointTotals {
  issued: number;
  used: number;
  expired: number;
  reclaimed: number;
}

export interface MemberBalance {
  balance: number;
  tier: string;
  earnRateBp: number;
  maxSpendBp: number;
  checkedInToday: boolean;
}

/** Mirrors LoyaltyDtos.HistoryItem. Points are signed: earns positive, spends and reclaims negative. */
export interface PointHistoryItem {
  id: string;
  kind: string;
  points: number;
  createdAt: string;
}

export interface AdjustResult {
  balance: number;
  applied: boolean;
}

/** Staff points console (A-12, A-13). The server enforces points:admin:read and points:admin:write. */
export const createPointsApi = (client: ApiClient) => ({
  policy: () => client.get<PointPolicy>("/v1/admin/points/policy"),
  totals: () => client.get<PointTotals>("/v1/admin/points/summary"),
  balance: (userId: number) => client.get<MemberBalance>(`/v1/admin/points/members/${userId}/balance`),
  history: (userId: number) => client.get<PointHistoryItem[]>(`/v1/admin/points/members/${userId}/history`, { limit: "50" }),
  grant: (userId: number, idempotencyKey: string, points: number, reason: string) =>
    client.send<AdjustResult>("POST", `/v1/admin/points/members/${userId}/grants`, { points, reason }, { "Idempotency-Key": idempotencyKey }),
  reclaim: (userId: number, idempotencyKey: string, points: number, reason: string) =>
    client.send<AdjustResult>("POST", `/v1/admin/points/members/${userId}/reclaims`, { points, reason }, { "Idempotency-Key": idempotencyKey }),
});
