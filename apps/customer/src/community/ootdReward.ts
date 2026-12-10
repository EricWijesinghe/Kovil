const DAY_MS = 86_400_000;

/** Whole days between a post's creation and now, never negative. */
export function daysSince(createdAt: string, now: number): number {
  return Math.max(0, Math.floor((now - Date.parse(createdAt)) / DAY_MS));
}

/** An OOTD keeps its earned points while it is inside the reclaim window; deleting inside it takes them back (C-66). */
export function pointsStillHeld(post: { kind: string; createdAt: string }, now: number, windowDays: number): boolean {
  return post.kind === "OOTD" && now - Date.parse(post.createdAt) <= windowDays * DAY_MS;
}
