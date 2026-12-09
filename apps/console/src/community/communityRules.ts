import type { ReportedPost } from "../api/types";
import { hasText } from "../trust/trustRules";
import type { UserSanctionKind } from "../api/trust";

/** Sanctions staff can put on a community author from the queue (A-20): posting restriction or suspension. */
export const COMMUNITY_SANCTION_KINDS: readonly UserSanctionKind[] = ["POSTING_RESTRICTION", "ACCOUNT_SUSPENSION"];

/** Hide only applies to visible posts; a deleted post cannot be hidden or deleted again. */
export const canHide = (post: Pick<ReportedPost, "status">): boolean => post.status === "VISIBLE";

export const canDelete = (post: Pick<ReportedPost, "status">): boolean => post.status !== "DELETED";

/** Every sanction and removal from the queue carries a reason. */
export const canSubmitSanction = (reason: string): boolean => hasText(reason);
