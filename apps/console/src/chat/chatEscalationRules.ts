const MS_PER_HOUR = 3_600_000;

/** Whole hours since the seller reply deadline was breached. Never negative. */
export const hoursSinceDelay = (delayedAt: string, nowMs: number): number =>
  Math.max(0, Math.floor((nowMs - Date.parse(delayedAt)) / MS_PER_HOUR));

/** Oldest breach first, so the longest-waiting chat is at the top. Does not mutate input. */
export const byOldestBreach = <T extends { delayedAt: string }>(rows: readonly T[]): T[] =>
  [...rows].sort((a, b) => Date.parse(a.delayedAt) - Date.parse(b.delayedAt));

/** The join action is offered until a Kovil admin has joined the thread (S-30). */
export const canJoinChat = (row: { adminJoined: boolean }): boolean => !row.adminJoined;
