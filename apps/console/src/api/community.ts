import type { ApiClient } from "./client";
import type { Page } from "./types";

/** Staff community moderation (server: community:moderate; sanctions by member id). */
export type CommunityPostStatus = "VISIBLE" | "HIDDEN" | "DELETED";
export type CommunitySanctionKind = "POSTING_LIMIT" | "SUSPENSION";

export interface ReportedPost {
  postId: string;
  kind: string;
  body: string;
  status: CommunityPostStatus;
  authorId: number;
  reportCount: number;
  latestReason: string | null;
  createdAt: string;
}

export const createCommunityApi = (client: ApiClient) => ({
  reports: (cursor?: string) => client.get<Page<ReportedPost>>("/v1/admin/community/reports", { cursor }),
  hide: (postId: string, reason: string) => client.send<void>("POST", `/v1/admin/community/posts/${postId}/hide`, { reason }),
  remove: (postId: string, reason: string) => client.send<void>("POST", `/v1/admin/community/posts/${postId}/delete`, { reason }),
  restore: (postId: string) => client.send<void>("POST", `/v1/admin/community/posts/${postId}/restore`),
  keep: (postId: string) => client.send<void>("POST", `/v1/admin/community/posts/${postId}/keep`),
  sanction: (memberId: number, kind: CommunitySanctionKind, reason: string) =>
    client.send<void>("POST", `/v1/admin/community/members/${memberId}/sanctions`, { kind, reason }),
  liftSanction: (memberId: number) => client.send<void>("POST", `/v1/admin/community/members/${memberId}/sanctions/lift`),
});
