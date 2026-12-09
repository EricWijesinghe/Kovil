import type { ApiClient } from "./client";

// Contract: backend AdminPointsController (/v1/admin/points). Amounts are points (KRW-denominated).
export interface PointsPolicy {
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

export interface PointsTotals {
  issued: number;
  used: number;
  expired: number;
  reclaimed: number;
  adminGranted: number;
}

export interface PointsHistoryItem {
  id: string;
  kind: string;
  points: number;
  createdAt: string;
}

export interface PointsAdjustment {
  id: string;
  direction: "GRANT" | "RECLAIM";
  points: number;
  reason: string;
  createdAt: string;
}

export interface MemberPoints {
  memberId: string;
  balance: number;
  tier: string;
  history: PointsHistoryItem[];
  adjustments: PointsAdjustment[];
}

export const createPointsApi = (api: ApiClient) => ({
  policy: () => api.get<PointsPolicy>("/v1/admin/points/policy"),
  savePolicy: (policy: PointsPolicy) => api.send<PointsPolicy>("PUT", "/v1/admin/points/policy", policy),
  totals: () => api.get<PointsTotals>("/v1/admin/points/totals"),
  member: (memberId: string) => api.get<MemberPoints>(`/v1/admin/points/members/${encodeURIComponent(memberId)}`),
  grant: (memberId: string, points: number, reason: string) =>
    api.send<PointsAdjustment>("POST", `/v1/admin/points/members/${encodeURIComponent(memberId)}/grants`, { points, reason }),
  reclaim: (memberId: string, points: number, reason: string) =>
    api.send<PointsAdjustment>("POST", `/v1/admin/points/members/${encodeURIComponent(memberId)}/reclaims`, { points, reason }),
});
