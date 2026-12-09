export const MAX_OOTD_TAGS = 5;

/** Points label with thousands separators, e.g. 1000 becomes "1,000P". */
export function formatPoints(points: number): string {
  return `${String(Math.abs(points)).replace(/\B(?=(\d{3})+(?!\d))/g, ",")}P`;
}

/** Copy key for the comment just posted: a points line, or a plain note once the daily cap is hit. */
export function commentPointsKey(pointsEarned: number): "community.comment.earned" | "community.comment.noPoints" {
  return pointsEarned > 0 ? "community.comment.earned" : "community.comment.noPoints";
}

export type TagToggle = { ok: true; tags: string[] } | { ok: false };

/** Adds or removes one tagged product; refuses a sixth tag instead of silently dropping it. */
export function toggleTag(tags: readonly string[], productId: string): TagToggle {
  if (tags.includes(productId)) return { ok: true, tags: tags.filter((id) => id !== productId) };
  if (tags.length >= MAX_OOTD_TAGS) return { ok: false };
  return { ok: true, tags: [...tags, productId] };
}
