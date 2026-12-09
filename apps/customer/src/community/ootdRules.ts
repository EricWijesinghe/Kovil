export const MAX_OOTD_TAGS = 5;
/** Points per comment; mirrors the loyalty comment reward (the API returns the granted amount). */
export const COMMENT_REWARD_POINTS = 10;

/** Points label with thousands separators, e.g. 1000 becomes "1,000P". */
export function formatPoints(points: number): string {
  return `${String(Math.abs(points)).replace(/\B(?=(\d{3})+(?!\d))/g, ",")}P`;
}

/** Comment reward as the API reports it. dailyCapPoints is 0 when no points apply (the author's own post). */
export interface CommentResult {
  readonly pointsEarned: number;
  readonly pointsToday: number;
  readonly dailyCapPoints: number;
}

export interface CommentNotice {
  readonly key: "community.comment.posted" | "community.comment.earned" | "community.comment.capped";
  readonly params: Readonly<Record<string, string>>;
}

/** Notice for the comment just posted: plain, points with today's running total, or the cap note. */
export function commentNotice(c: CommentResult): CommentNotice {
  const cap = formatPoints(c.dailyCapPoints);
  if (c.dailyCapPoints === 0) return { key: "community.comment.posted", params: {} };
  if (c.pointsEarned > 0) {
    return { key: "community.comment.earned", params: { points: formatPoints(c.pointsEarned), today: formatPoints(c.pointsToday), cap } };
  }
  return { key: "community.comment.capped", params: { cap } };
}

/** An OOTD needs a photo before it can be posted; questions never do. Returns the copy key to show, or null. */
export function ootdBlocker(kind: "OOTD" | "QUESTION", photoMediaId: string | null): "community.write.photoRequired" | null {
  return kind === "OOTD" && !photoMediaId ? "community.write.photoRequired" : null;
}

export type TagToggle = { ok: true; tags: string[] } | { ok: false };

/** Adds or removes one tagged product; refuses a sixth tag instead of silently dropping it. */
export function toggleTag(tags: readonly string[], productId: string): TagToggle {
  if (tags.includes(productId)) return { ok: true, tags: tags.filter((id) => id !== productId) };
  if (tags.length >= MAX_OOTD_TAGS) return { ok: false };
  return { ok: true, tags: [...tags, productId] };
}
