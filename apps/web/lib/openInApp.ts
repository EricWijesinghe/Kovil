export const OPEN_APP_DISMISS_KEY = "k-open-app-dismissed";
const DAY_MS = 24 * 60 * 60 * 1000;
export const OPEN_APP_SNOOZE_MS = 7 * DAY_MS;

/** True while a dismissal stamped at `dismissedAt` (epoch ms) still hides the banner. */
export function isOpenAppSnoozed(dismissedAt: number | null, now: number): boolean {
  return dismissedAt !== null && now - dismissedAt < OPEN_APP_SNOOZE_MS;
}

/** Parses the stored stamp; anything unparseable counts as never dismissed. */
export function parseDismissStamp(raw: string | null): number | null {
  if (raw === null) return null;
  const at = Number(raw);
  return Number.isFinite(at) ? at : null;
}
