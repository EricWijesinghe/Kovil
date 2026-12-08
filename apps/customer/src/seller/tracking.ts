/** Undo window for a tracking entry; mirrors ShipmentUndoWindow.WINDOW on the server. */
export const UNDO_WINDOW_MS = 30 * 60 * 1000;

/** Carrier codes shown as courier chips; lowercase to match shipment.ts validation (registry: V65__carrier_codes). */
export const COURIER_CODES = ["cj_logistics", "hanjin", "lotte", "epost", "logen", "kdexp", "daesin", "ilyang"] as const;

const TRACKING = /^[A-Za-z0-9-]{4,40}$/;

/** Barcode or typed tracking number: trimmed, 4 to 40 letters, digits or hyphens. */
export function isValidTrackingNumber(value: string): boolean {
  return TRACKING.test(value.trim());
}

/** True while a shipment marked at `shippedAtMs` can still be taken back at `nowMs`. */
export function isUndoOpen(shippedAtMs: number, nowMs: number): boolean {
  return nowMs >= shippedAtMs && nowMs < shippedAtMs + UNDO_WINDOW_MS;
}

/** Remaining whole seconds of the undo window, never negative. */
export function undoSecondsLeft(shippedAtMs: number, nowMs: number): number {
  return Math.max(0, Math.ceil((shippedAtMs + UNDO_WINDOW_MS - nowMs) / 1000));
}

/** Short haptic tick on a successful scan; no-op where the platform has no vibration API. */
export function vibrateTick(ms = 30): void {
  const nav = (globalThis as { navigator?: { vibrate?: (pattern: number) => boolean } }).navigator;
  if (typeof nav?.vibrate === "function") nav.vibrate(ms);
}
