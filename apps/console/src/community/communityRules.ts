import type { ReportedPost } from "../api/community";

/** Hiding applies to a visible post only; a hidden or deleted post already has that state. */
export const canHide = (post: ReportedPost): boolean => post.status === "VISIBLE";

/** Deleting is final, so it is offered for any post not already deleted. */
export const canDelete = (post: ReportedPost): boolean => post.status !== "DELETED";
