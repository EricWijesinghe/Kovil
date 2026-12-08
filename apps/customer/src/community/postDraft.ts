export const MAX_POST_CHARS = 1000;
export const MAX_COMMENT_CHARS = 300;

export type DraftResult = { ok: true; body: string } | { ok: false; errorKey: string };

/** Trims and checks a post or question body before it leaves the device. */
export function validateBody(raw: string, limit: number = MAX_POST_CHARS): DraftResult {
  const body = raw.trim();
  if (body.length === 0) return { ok: false, errorKey: "community.err.empty" };
  if (body.length > limit) return { ok: false, errorKey: "community.err.tooLong" };
  return { ok: true, body };
}
