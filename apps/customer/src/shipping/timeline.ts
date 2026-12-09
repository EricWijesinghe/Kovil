import type { ShipmentEventView, ShipmentStatus } from "../api/shipping";

export const TRACK_STEPS: readonly ShipmentStatus[] = ["REGISTERED", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED"];

export type StepState = "done" | "current" | "todo";
export interface TimelineStep {
  status: ShipmentStatus;
  state: StepState;
  /** Latest scan of this step, when the carrier reported one. */
  event: ShipmentEventView | null;
}

/** Korean carriers record scans in Seoul time; the buyer reads those times, not their own zone. */
const SCAN_ZONE = "Asia/Seoul";

/** "Dec 8, 07:42" in Seoul time, the way the carrier scan reads. */
export function formatScanTime(iso: string, locale = "en-US"): string {
  return new Intl.DateTimeFormat(locale, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit", hour12: false, timeZone: SCAN_ZONE }).format(new Date(iso));
}

/**
 * Maps a shipment status onto the four-step track and attaches each step's latest scan.
 * shortcut: EXCEPTION has no place in the sequence, so it shows REGISTERED as current plus an exception flag; upgrade when the carrier gives an exception step.
 */
export function buildTimeline(status: ShipmentStatus, events: readonly ShipmentEventView[] = []): { steps: TimelineStep[]; exception: boolean } {
  const exception = status === "EXCEPTION";
  const idx = exception ? 0 : TRACK_STEPS.indexOf(status);
  const steps = TRACK_STEPS.map((s, i): TimelineStep => ({
    status: s,
    state: i < idx ? "done" : i === idx ? "current" : "todo",
    event: latestScan(events, s),
  }));
  return { steps, exception };
}

/** The most recent scan recorded for one status; events arrive oldest first. */
export function latestScan(events: readonly ShipmentEventView[], status: ShipmentStatus): ShipmentEventView | null {
  const matches = events.filter((e) => e.status === status);
  return matches.at(-1) ?? null;
}
