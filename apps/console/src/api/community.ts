import type { ApiClient } from "./client";

// Contract: backend AdminCommunityController (/v1/admin/community).
export type CommunityRestrictionKind = "POSTING_RESTRICTED" | "SUSPENDED";

export interface ReportedPost {
  postId: string;
  kind: string;
  status: "VISIBLE" | "HIDDEN" | "DELETED";
  reportCount: number;
  bodyPreview: string;
  authorId: string;
  createdAt: string;
}

export interface RestrictionView {
  kind: CommunityRestrictionKind;
  endsAt: string | null;
}

export const createCommunityApi = (api: ApiClient) => ({
  reports: (limit?: number) => api.get<ReportedPost[]>("/v1/admin/community/reports", { limit: limit === undefined ? undefined : String(limit) }),
  hide: (postId: string) => api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/hide`),
  restore: (postId: string) => api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/restore`),
  remove: (postId: string) => api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/delete`),
  restrict: (memberId: string, kind: CommunityRestrictionKind, reason: string) =>
    api.send<RestrictionView>("POST", `/v1/admin/community/members/${encodeURIComponent(memberId)}/restrictions`, { kind, reason }),
  lift: (memberId: string) => api.send<void>("POST", `/v1/admin/community/members/${encodeURIComponent(memberId)}/restrictions/lift`),
});
