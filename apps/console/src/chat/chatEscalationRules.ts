const MS_PER_HOUR = 3_600_000;

/** Whole hours since the seller reply deadline was breached. Never negative. */
export const hoursSinceDelay = (delayedAt: string, nowMs: number): number =>
  Math.max(0, Math.floor((nowMs - Date.parse(delayedAt)) / MS_PER_HOUR));

/** Oldest breach first, so the longest-waiting chat is at the top. Does not mutate input. */
export const byOldestBreach = <T extends { delayedAt: string }>(rows: readonly T[]): T[] =>
  [...rows].sort((a, b) => Date.parse(a.delayedAt) - Date.parse(b.delayedAt));

/** Backend limit for a chat message body (ChatDtos.MAX_BODY_LENGTH). */
export const ADMIN_REPLY_MAX = 2000;

/** Error key for an admin reply that cannot be sent, or null when it can. Trims before checking. */
export const adminReplyProblem = (draft: string): "chatDeadline.reply.empty" | "chatDeadline.reply.tooLong" | null => {
  const body = draft.trim();
  if (body.length === 0) return "chatDeadline.reply.empty";
  if (body.length > ADMIN_REPLY_MAX) return "chatDeadline.reply.tooLong";
  return null;
};
