import type { ReturnFilter, ReturnStatus, ReturnView } from "../api/returns";

/** Happy-path order; REJECTED and INSPECTION_FAILED branch off it. */
export const RETURN_PATH: readonly ReturnStatus[] = ["REQUESTED", "APPROVED", "PICKUP_SCHEDULED", "RECEIVED", "COMPLETED"];

/** Last happy-path stage reached before a terminal off-path status. */
const OFF_PATH_PREDECESSOR: Partial<Record<ReturnStatus, ReturnStatus>> = {
  REJECTED: "REQUESTED",
  INSPECTION_FAILED: "RECEIVED",
};

export type StepState = "done" | "current" | "pending" | "terminal";
export interface TimelineStep {
  status: ReturnStatus;
  state: StepState;
}

/**
 * Status path derived from current status only: the contract has no per-transition timestamps.
 * shortcut: no real history, add a timeline array to ReturnView to show actual transition times.
 */
export const timelineFor = (status: ReturnStatus): TimelineStep[] => {
  const idx = RETURN_PATH.indexOf(status);
  if (idx >= 0) {
    return RETURN_PATH.map((s, i) => ({ status: s, state: i < idx ? "done" : i === idx ? "current" : "pending" }));
  }
  const last = OFF_PATH_PREDECESSOR[status];
  const reached = last ? RETURN_PATH.indexOf(last) : -1;
  const done = RETURN_PATH.slice(0, reached + 1).map((s) => ({ status: s, state: "done" as const }));
  return [...done, { status, state: "terminal" }];
};

/** Refund exists only for a completed return (server sets it on COMPLETED RETURN). */
export const refundKrw = (view: Pick<ReturnView, "kind" | "status" | "refundAmountKrw">): number | undefined =>
  view.kind === "RETURN" && view.status === "COMPLETED" && view.refundAmountKrw !== null ? view.refundAmountKrw : undefined;

/** "CARRIER · tracking" when both exist, else undefined. */
export const pickupLabel = (view: Pick<ReturnView, "pickupCarrier" | "pickupTrackingNo">): string | undefined =>
  view.pickupCarrier && view.pickupTrackingNo ? `${view.pickupCarrier} · ${view.pickupTrackingNo}` : undefined;

/** Blank selects mean "all"; undefined keeps the query string clean. */
export const toReturnFilter = (status: string, kind: string): ReturnFilter => ({
  status: (status || undefined) as ReturnStatus | undefined,
  kind: (kind || undefined) as ReturnFilter["kind"],
});
