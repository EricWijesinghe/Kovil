import type { PointPolicy } from "../api/points";

/** Pure form rules for the points screen. Errors are i18n keys, translated by the screen. */
export const MAX_POLICY_AMOUNT = 100_000;
export const MAX_COMMENT_DAILY = 1_000;
export const MAX_VALIDITY_MONTHS = 60;
export const MAX_MANUAL_POINTS = 1_000_000;
export const MAX_REASON_LENGTH = 500;

export interface PolicyForm {
  reviewTextPoints: string;
  reviewPhotoPoints: string;
  ootdPoints: string;
  commentPoints: string;
  commentDailyMax: string;
  validityMonths: string;
}

export interface ManualForm {
  userId: string;
  points: string;
  reason: string;
}

export type Parsed<T> = { ok: true; value: T } | { ok: false; errors: string[] };

/** Whole-number text, no sign, no separators. Returns null for anything else. */
export function wholeNumber(text: string): number | null {
  const trimmed = text.trim();
  return /^\d+$/.test(trimmed) ? Number(trimmed) : null;
}

const inRange = (text: string, max: number, min = 0): number | null => {
  const n = wholeNumber(text);
  return n !== null && n >= min && n <= max ? n : null;
};

export function parsePolicy(form: PolicyForm): Parsed<PointPolicy> {
  const errors: string[] = [];
  const amount = (text: string) => {
    const n = inRange(text, MAX_POLICY_AMOUNT);
    if (n === null) errors.push("pts.err.amount");
    return n ?? 0;
  };
  const value: PointPolicy = {
    reviewTextPoints: amount(form.reviewTextPoints),
    reviewPhotoPoints: amount(form.reviewPhotoPoints),
    ootdPoints: amount(form.ootdPoints),
    commentPoints: amount(form.commentPoints),
    commentDailyMax: inRange(form.commentDailyMax, MAX_COMMENT_DAILY) ?? -1,
    validityMonths: inRange(form.validityMonths, MAX_VALIDITY_MONTHS, 1) ?? -1,
  };
  if (value.commentDailyMax < 0) errors.push("pts.err.dailyLimit");
  if (value.validityMonths < 0) errors.push("pts.err.validity");
  return errors.length === 0 ? { ok: true, value } : { ok: false, errors };
}

export function parseManual(form: ManualForm): Parsed<{ userId: number; points: number; reason: string }> {
  const errors: string[] = [];
  const userId = wholeNumber(form.userId);
  if (userId === null || userId < 1) errors.push("pts.err.member");
  const points = inRange(form.points, MAX_MANUAL_POINTS, 1);
  if (points === null) errors.push("pts.err.points");
  const reason = form.reason.trim();
  if (reason.length === 0 || reason.length > MAX_REASON_LENGTH) errors.push("pts.err.reason");
  return errors.length === 0 && userId !== null && points !== null
    ? { ok: true, value: { userId, points, reason } }
    : { ok: false, errors };
}
