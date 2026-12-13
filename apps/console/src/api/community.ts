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

/** Kovil operator post as the seed screen lists it. */
export interface OperatorPost {
  postId: string;
  body: string;
  likeCount: number;
  pinnedAt: string;
}

export interface OperatorPostDraft {
  kind: "OOTD" | "QUESTION";
  body: string;
  productIds: string[];
  /** Approved COMMUNITY upload; required for OOTD. */
  photoMediaId: string | null;
  pinned: boolean;
}

export interface RestrictionView {
  kind: CommunityRestrictionKind;
  endsAt: string | null;
}

export const createCommunityApi = (api: ApiClient) => ({
  reports: (limit?: number) =>
    api.get<ReportedPost[]>("/v1/admin/community/reports", {
      limit: limit === undefined ? undefined : String(limit),
    }),
  hide: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/hide`),
  restore: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/restore`),
  keep: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/keep`),
  remove: (postId: string, reason: string) =>
    api.send<void>("POST", `/v1/admin/community/posts/${encodeURIComponent(postId)}/delete`, { reason }),
  restrict: (memberId: string, kind: CommunityRestrictionKind, reason: string) =>
    api.send<RestrictionView>(
      "POST",
      `/v1/admin/community/members/${encodeURIComponent(memberId)}/restrictions`,
      { kind, reason },
    ),
  lift: (memberId: string) =>
    api.send<void>("POST", `/v1/admin/community/members/${encodeURIComponent(memberId)}/restrictions/lift`),
  pinnedOperatorPosts: () =>
    api.get<OperatorPost[]>("/v1/admin/community/operator-posts/pinned", { limit: "50" }),
  createOperatorPost: (body: OperatorPostDraft) =>
    api.send<{ postId: string }>("POST", "/v1/admin/community/operator-posts", body),
  pinOperatorPost: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/operator-posts/${encodeURIComponent(postId)}/pin`),
  unpinOperatorPost: (postId: string) =>
    api.send<void>("POST", `/v1/admin/community/operator-posts/${encodeURIComponent(postId)}/unpin`),
});
