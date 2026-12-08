import type { ApiClient } from "./client";

export type SanctionKind = "POSTING_RESTRICTION" | "SUSPENSION";

/** Mirrors CommunityAdminDtos.ReportedPost. Reporter identities are never returned. */
export interface ReportedPost {
  id: string;
  kind: "OOTD" | "QUESTION";
  status: "VISIBLE" | "HIDDEN" | "DELETED";
  reportCount: number;
  authorId: number;
  excerpt: string;
  reasons: string | null;
  createdAt: string;
}

export interface SeedPost {
  id: string;
  kind: "OOTD" | "QUESTION";
  body: string;
  status: "VISIBLE" | "HIDDEN" | "DELETED";
  pinned: boolean;
  createdAt: string;
}

export interface SanctionView {
  id: string;
  kind: SanctionKind;
  reason: string;
  startsAt: string;
  expiresAt: string | null;
  liftedAt: string | null;
}

export interface SeedPostBody {
  kind: "OOTD" | "QUESTION";
  body: string;
  photoKey: string | null;
  productIds: string[];
  pinned: boolean;
}

/** Staff community console (A-20, A-21). The server enforces community:admin:read and community:admin:write. */
export const createCommunityAdminApi = (client: ApiClient) => ({
  reports: () => client.get<ReportedPost[]>("/v1/admin/community/reports"),
  hide: (postId: string) => client.send<{ id: string; status: string }>("POST", `/v1/admin/community/posts/${postId}/hide`),
  restore: (postId: string) => client.send<{ id: string; status: string }>("POST", `/v1/admin/community/posts/${postId}/restore`),
  remove: (postId: string) => client.send<{ id: string; status: string }>("POST", `/v1/admin/community/posts/${postId}/delete`),
  sanctions: (userId: number) => client.get<SanctionView[]>(`/v1/admin/community/users/${userId}/sanctions`),
  restrict: (userId: number, kind: SanctionKind, reason: string) =>
    client.send<SanctionView>("POST", `/v1/admin/community/users/${userId}/sanctions`, { kind, reason }),
  lift: (sanctionId: string) => client.send<void>("POST", `/v1/admin/community/sanctions/${sanctionId}/lift`),
  seeds: () => client.get<SeedPost[]>("/v1/admin/community/seed-posts"),
  createSeed: (body: SeedPostBody) => client.send<string>("POST", "/v1/admin/community/seed-posts", body),
  pin: (postId: string) => client.send<void>("POST", `/v1/admin/community/seed-posts/${postId}/pin`),
  unpin: (postId: string) => client.send<void>("POST", `/v1/admin/community/seed-posts/${postId}/unpin`),
});
