import type { ReviewView } from "../api/sellerOps";

export const REPLY_MAX = 1000;

/** Replies go only to published reviews of my own products (openapi: "published review"). */
export const canReply = (r: Pick<ReviewView, "status">): boolean => r.status === "PUBLISHED";

/** Returns an i18n key when the reply is unusable; null when valid. */
export function validateReply(body: string): string | null {
  const v = body.trim();
  if (v.length === 0) return "sellerOps.errors.replyRequired";
  if (v.length > REPLY_MAX) return "sellerOps.errors.replyTooLong";
  return null;
}
