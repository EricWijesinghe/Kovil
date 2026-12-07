import type { ShipmentStatus } from "../api/shipping";

export const TRACK_STEPS: readonly ShipmentStatus[] = ["REGISTERED", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED"];

export type StepState = "done" | "current" | "todo";
export interface TimelineStep {
  status: ShipmentStatus;
  state: StepState;
}

/**
 * Maps a shipment status onto the four-step track.
 * shortcut: EXCEPTION has no place in the sequence and the contract serves no status history, so it shows REGISTERED as current plus an exception flag; upgrade when history is served.
 */
export function buildTimeline(status: ShipmentStatus): { steps: TimelineStep[]; exception: boolean } {
  const exception = status === "EXCEPTION";
  const idx = exception ? 0 : TRACK_STEPS.indexOf(status);
  const steps = TRACK_STEPS.map((s, i): TimelineStep => ({
    status: s,
    state: i < idx ? "done" : i === idx ? "current" : "todo",
  }));
  return { steps, exception };
}
