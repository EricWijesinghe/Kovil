import type { ApiClient } from "./client";

/** Admin points screens (A-12, A-13). Mirrors backend AdminPointsDtos; ADMIN only. */
export interface PointPolicy {
  reviewTextPoints: number;
  reviewPhotoPoints: number;
  ootdPoints: number;
  commentPoints: number;
  commentDailyMax: number;
  validityMonths: number;
}

export interface PointsTotals {
  month: string;
  issued: number;
  used: number;
  expiredOrReclaimed: number;
}

export interface MemberPointEntry {
  id: string;
  kind: string;
  points: number;
  createdAt: string;
  reason: string | null;
}

export interface MemberPoints {
  userId: number;
  balance: number;
  owed: number;
  entries: MemberPointEntry[];
}

/** Manual grant or reclaim. requestId is generated per submit so a double click posts once. */
export interface ManualPointsBody {
  requestId: string;
  points: number;
  reason: string;
}

export const createPointsAdminApi = (api: ApiClient) => ({
  policy: () => api.get<PointPolicy>("/v1/admin/points/policy"),
  changePolicy: (body: PointPolicy) => api.send<PointPolicy>("PUT", "/v1/admin/points/policy", body),
  totals: () => api.get<PointsTotals>("/v1/admin/points/totals"),
  member: (userId: number) => api.get<MemberPoints>(`/v1/admin/points/members/${userId}`),
  grant: (userId: number, body: ManualPointsBody) =>
    api.send<MemberPoints>("POST", `/v1/admin/points/members/${userId}/grant`, body),
  reclaim: (userId: number, body: ManualPointsBody) =>
    api.send<MemberPoints>("POST", `/v1/admin/points/members/${userId}/reclaim`, body),
});
