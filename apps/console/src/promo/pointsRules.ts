/** Largest single grant or reclaim. Mirrors LoyaltyPolicy.MAX_ADJUST_POINTS on the server. */
export const MAX_ADJUST_POINTS = 1_000_000;
export const MAX_REASON_LENGTH = 200;

export type AdjustError = "amount" | "reason" | "member";

export type ParsedAdjust = { ok: true; points: number; reason: string } | { ok: false; error: AdjustError };

/** Member ids are positive integers; the lookup field never sends free text to the API path. */
export const parseMemberId = (input: string): number | null => {
  const trimmed = input.trim();
  if (!/^\d+$/.test(trimmed)) return null;
  const id = Number(trimmed);
  return Number.isSafeInteger(id) && id > 0 ? id : null;
};

/** Validates a grant or reclaim form: whole points in 1..cap and a non-blank reason within the server limit. */
export const parseAdjust = (pointsInput: string, reasonInput: string): ParsedAdjust => {
  const trimmed = pointsInput.trim();
  const points = /^\d+$/.test(trimmed) ? Number(trimmed) : Number.NaN;
  if (!Number.isSafeInteger(points) || points < 1 || points > MAX_ADJUST_POINTS) return { ok: false, error: "amount" };
  const reason = reasonInput.trim();
  if (reason.length === 0 || reason.length > MAX_REASON_LENGTH) return { ok: false, error: "reason" };
  return { ok: true, points, reason };
};

/** Signed display for a ledger row: earns get a plus sign, spends and reclaims a minus. */
export const signedPoints = (points: number): string => `${points >= 0 ? "+" : "−"}${Math.abs(points).toLocaleString("en-US")}`;
