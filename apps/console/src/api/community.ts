import type { ApiClient } from "./client";
import type { Page } from "./types";

/** Mirrors CommunityDtos.ModerationAction. HIDE and DELETE both reclaim the author's points. */
export const MODERATION_ACTIONS = ["HIDE", "DELETE"] as const;
export type ModerationAction = (typeof MODERATION_ACTIONS)[number];

/** Mirrors CommunityDtos.ReportedPost. `authorId` is the author's public id, never the internal id. */
export interface ReportedPost {
  id: string;
  kind: "OOTD" | "QUESTION";
  body: string;
  authorId: string;
  status: "VISIBLE" | "HIDDEN" | "DELETED";
  reportCount: number;
  createdAt: string;
}

export const createCommunityApi = (client: ApiClient) => ({
  /** Posts with at least one report, newest first. Permission community:moderate. */
  reports: (cursor?: string) => client.get<Page<ReportedPost>>("/v1/admin/community/reports", { cursor }),
  moderate: (postId: string, action: ModerationAction) =>
    client.send<void>("POST", `/v1/admin/community/posts/${postId}/moderation`, { action }),
});

export type CommunityApi = ReturnType<typeof createCommunityApi>;
