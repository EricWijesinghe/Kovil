import type { ApiClient } from "./client";
import type { Page } from "./ops";

// Notices: backend NoticeAdminController (/v1/admin/notices, content:publish; console PR #794).
export type NoticeAudience = "CONSUMER" | "SELLER";

export interface NoticeView {
  id: string;
  audience: NoticeAudience;
  title: string;
  inboxCopy: boolean;
  createdAt: string;
}

export interface NoticeDraft {
  audience: NoticeAudience;
  title: string;
  body: string;
  inboxCopy: boolean;
}

// Members: support lookup with masked PII (A-22).
export interface UserSearchHit {
  id: string;
  displayName: string;
  phoneMasked: string | null;
  emailMasked: string | null;
  joinedAt: string | null;
  orderCount: number;
  nationalityCode: string | null;
}

export interface SupportUserView {
  id: string;
  displayName: string;
  phoneMasked: string | null;
  emailMasked: string | null;
  roles: string[];
  status: string;
  orders: { id: string; status: string; totalKrw: number; placedAt: string }[];
  tickets: { id: string; subject: string; status: string; updatedAt: string }[];
  sanctions: {
    id: string;
    type: string;
    status: string;
    reason: string;
    issuedAt: string;
    expiresAt: string | null;
  }[];
}

export interface RevealedContact {
  phone: string | null;
  email: string | null;
}

// Coupons (A-11) and points (A-12, A-13).
export interface CouponView {
  id: string;
  name: string;
  funding: "PLATFORM" | "SELLER";
  kind: "FIXED" | "PERCENT";
  valueKrw: number | null;
  percent: number | null;
  capKrw: number | null;
  minSpendKrw: number;
  startsAt: string;
  endsAt: string;
  totalQuota: number | null;
  redeemedCount: number;
  status: "ACTIVE" | "PAUSED" | "STOPPED";
}

export interface PointsTotals {
  issued: number;
  used: number;
  expired: number;
  reclaimed: number;
  adminGranted: number;
}

export interface MemberPoints {
  memberId: string;
  balance: number;
  tier: string;
  history: { id: string; kind: string; points: number; createdAt: string }[];
  adjustments: {
    id: string;
    direction: "GRANT" | "RECLAIM";
    points: number;
    reason: string;
    createdAt: string;
  }[];
}

export const createContentApi = (api: ApiClient) => ({
  notices: (audience: NoticeAudience) =>
    api.get<NoticeView[]>("/v1/admin/notices", { audience, limit: "20" }),
  publishNotice: (draft: NoticeDraft) => api.send<{ id: string }>("POST", "/v1/admin/notices", draft),

  searchUsers: (q: string, cursor?: string) =>
    api.get<Page<UserSearchHit>>("/v1/admin/users/search", { q, cursor }),
  supportView: (id: string) =>
    api.get<SupportUserView>(`/v1/admin/users/${encodeURIComponent(id)}/support-view`),
  /** Needs support:pii:reveal; the reason is stored with the audit event. May answer 412 for step-up. */
  revealContact: (id: string, reason: string, headers?: Record<string, string>) =>
    api.send<RevealedContact>(
      "POST",
      `/v1/admin/users/${encodeURIComponent(id)}/pii-reveal`,
      { reason },
      headers,
    ),

  coupons: () => api.get<CouponView[]>("/v1/admin/coupons"),
  stopCoupon: (id: string) =>
    api.send<CouponView>("POST", `/v1/admin/coupons/${encodeURIComponent(id)}/stop`),

  pointsTotals: () => api.get<PointsTotals>("/v1/admin/points/totals"),
  memberPoints: (memberId: string) =>
    api.get<MemberPoints>(`/v1/admin/points/members/${encodeURIComponent(memberId)}`),
  grantPoints: (memberId: string, points: number, reason: string) =>
    api.send<unknown>("POST", `/v1/admin/points/members/${encodeURIComponent(memberId)}/grants`, {
      points,
      reason,
    }),
  reclaimPoints: (memberId: string, points: number, reason: string) =>
    api.send<unknown>("POST", `/v1/admin/points/members/${encodeURIComponent(memberId)}/reclaims`, {
      points,
      reason,
    }),
});

export type ContentApi = ReturnType<typeof createContentApi>;
