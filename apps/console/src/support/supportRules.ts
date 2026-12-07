import type { SupportStatus } from "./supportApi";

/** Minutes left before a first-response target counts as at risk. */
export const AT_RISK_MINUTES = 60;

export type SlaState = "ok" | "atRisk" | "breached" | "done";

/** SLA badge for the queue. Tickets that already got a first response are not timed any more. */
export function slaState(
  firstResponseDueAt: string,
  firstRespondedAt: string | null,
  status: SupportStatus,
  nowMs: number,
): SlaState {
  if (status === "RESOLVED" || status === "CLOSED") return "done";
  if (firstRespondedAt) return "ok";
  const dueMs = Date.parse(firstResponseDueAt);
  if (nowMs > dueMs) return "breached";
  return dueMs - nowMs <= AT_RISK_MINUTES * 60_000 ? "atRisk" : "ok";
}

/** Staff can reply on any ticket except a closed one. */
export function canStaffReply(status: SupportStatus): boolean {
  return status !== "CLOSED";
}

/** Assignment is by public id; blank input means unassign. */
export function assigneeInput(raw: string): string | null {
  const trimmed = raw.trim();
  return trimmed.length === 0 ? null : trimmed;
}
