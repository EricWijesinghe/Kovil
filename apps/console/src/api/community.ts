import type { ApiClient } from "./client";
<<<<<<< HEAD
import type { Page } from "./types";

/** Product tagged on an operator post. */
export interface OperatorPostProduct {
  productId: string;
  title: string;
  priceKrw: number;
}

/** Operator (Kovil account) post as the console lists it. */
export interface OperatorPost {
  id: string;
  kind: string;
  body: string;
  products: OperatorPostProduct[];
  pinned: boolean;
  createdAt: string;
}

export interface SeedPostDraft {
  kind: "OOTD";
  body: string;
  lang: string;
  productIds: string[];
  pinned: boolean;
}

/** Operator seed posts. Writes need ADMIN or DEVELOPER on the server. */
export const createCommunityOpsApi = (client: ApiClient) => ({
  list: (cursor?: string) => client.get<Page<OperatorPost>>("/v1/admin/community/seed-posts", { cursor }),
  create: (draft: SeedPostDraft) => client.send<{ id: string }>("POST", "/v1/admin/community/seed-posts", draft),
  setPinned: (id: string, pinned: boolean) =>
    client.send<void>("PATCH", `/v1/admin/community/seed-posts/${id}/pin`, { pinned }),
});

export type CommunityOpsApi = ReturnType<typeof createCommunityOpsApi>;
=======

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
>>>>>>> origin/main
