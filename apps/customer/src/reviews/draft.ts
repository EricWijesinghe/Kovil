import type { FitSize, ReviewRequest } from "../api/reviewTypes";

export const TITLE_MAX = 100;
export const BODY_MAX = 2000;
export const USUAL_SIZE_MAX = 20;
const HEIGHT_RANGE = [100, 250] as const;
const WEIGHT_RANGE = [25, 300] as const;

export interface ReviewDraft {
  rating: number;
  fit?: FitSize | undefined;
  title: string;
  body: string;
  heightCm: string;
  weightKg: string;
  usualSize: string;
  bodyOptIn: boolean;
  /** READY REVIEW uploads, in display order. */
  mediaIds?: string[] | undefined;
}

export const MAX_PHOTOS = 5;

export type DraftResult = { ok: true; value: ReviewRequest } | { ok: false; errorKey: string };

/** Empty string means "not given" (undefined); a non-integer or out-of-range value means null (invalid). */
function parseOptional(raw: string, [min, max]: readonly [number, number]): number | undefined | null {
  const t = raw.trim();
  if (t === "") return undefined;
  const n = Number(t);
  return Number.isInteger(n) && n >= min && n <= max ? n : null;
}

/** Client-side check mirroring the contract bounds; the server stays the authority. */
export function toReviewRequest(d: ReviewDraft, minChars = 0): DraftResult {
  if (!Number.isInteger(d.rating) || d.rating < 1 || d.rating > 5) return { ok: false, errorKey: "reviews.err.rating" };
  if (d.title.trim().length > TITLE_MAX) return { ok: false, errorKey: "reviews.err.title" };
  if (d.body.trim().length > BODY_MAX) return { ok: false, errorKey: "reviews.err.body" };
  if (d.body.trim().length < minChars) return { ok: false, errorKey: "reviewWrite.err.minChars" };
  const base: ReviewRequest = {
    rating: d.rating,
    fit: d.fit,
    title: d.title.trim() || undefined,
    body: d.body.trim() || undefined,
    bodyOptIn: d.bodyOptIn,
    ...(d.mediaIds && d.mediaIds.length > 0 ? { mediaIds: d.mediaIds.slice(0, MAX_PHOTOS) } : {}),
  };
  if (!d.bodyOptIn) return { ok: true, value: base };
  const heightCm = parseOptional(d.heightCm, HEIGHT_RANGE);
  const weightKg = parseOptional(d.weightKg, WEIGHT_RANGE);
  if (heightCm === null || weightKg === null) return { ok: false, errorKey: "reviews.err.bodyRange" };
  const usualSize = d.usualSize.trim() || undefined;
  if (usualSize !== undefined && usualSize.length > USUAL_SIZE_MAX) return { ok: false, errorKey: "reviews.err.usualSize" };
  return { ok: true, value: { ...base, heightCm, weightKg, usualSize } };
}

/** Form state from an existing review (edit) or blank (new). */
export function initialDraft(r?: { rating: number; fit: FitSize | null; title: string | null; body: string; heightCm: number | null; weightKg: number | null; usualSize?: string | null }): ReviewDraft {
  return {
    rating: r?.rating ?? 0,
    fit: r?.fit ?? undefined,
    title: r?.title ?? "",
    body: r?.body ?? "",
    heightCm: r?.heightCm?.toString() ?? "",
    weightKg: r?.weightKg?.toString() ?? "",
    usualSize: r?.usualSize ?? "",
    bodyOptIn: r !== undefined && (r.heightCm !== null || r.weightKg !== null),
  };
}
