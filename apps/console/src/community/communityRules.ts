import type { CommunityPostStatus } from "../api/community";

/** Restore only applies to a post hidden by staff or by the auto-hide threshold. */
export const canRestore = (status: CommunityPostStatus): boolean => status === "HIDDEN";

/** Hide and delete apply to a live post; a deleted post is out of the queue. */
export const canRemove = (status: CommunityPostStatus): boolean => status !== "DELETED";
