const MINUTE_MS = 60_000;
const DAY_MS = 24 * 60 * MINUTE_MS;
/** Spec 1.7: apply_at must be at least 5 minutes and at most 30 days ahead. */
export const MIN_LEAD_MS = 5 * MINUTE_MS;
export const MAX_LEAD_MS = 30 * DAY_MS;

export type ScheduleError = "cc.err.schedule.invalid" | "cc.err.schedule.tooSoon" | "cc.err.schedule.tooFar";

/** Checks an ISO apply time against the lead-time window. Returns an i18n key or null. */
export function validateApplyAt(applyAtIso: string, nowMs: number): ScheduleError | null {
  const at = Date.parse(applyAtIso);
  if (Number.isNaN(at)) return "cc.err.schedule.invalid";
  if (at - nowMs < MIN_LEAD_MS) return "cc.err.schedule.tooSoon";
  if (at - nowMs > MAX_LEAD_MS) return "cc.err.schedule.tooFar";
  return null;
}

/** Converts a datetime-local value (local wall time) to ISO. Empty or unparsable input yields null. */
export const localToIso = (local: string): string | null => {
  if (!local) return null;
  const ms = Date.parse(local);
  return Number.isNaN(ms) ? null : new Date(ms).toISOString();
};
