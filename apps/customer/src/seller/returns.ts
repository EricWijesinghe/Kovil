import type { ReturnStatus, ReturnView } from "../api/sellerOps";

export const REASON_MAX = 500;
export const NOTE_MAX = 500;

/** Approve and reject are only valid while the return awaits a decision (openapi 409 otherwise). */
export const canDecide = (r: Pick<ReturnView, "status">): boolean => r.status === "REQUESTED";
/** Approved claims wait for the buyer to ship the item back. */
export const awaitsReturn = (r: Pick<ReturnView, "status">): boolean => r.status === "APPROVED";
/** The pickup copy is needed from approval until the goods are back at the seller. */
export const canCopyPickup = (r: Pick<ReturnView, "status">): boolean =>
  r.status === "APPROVED" || r.status === "PICKUP_SCHEDULED";
/** Inspection runs once the seller has received the goods back. */
export const canInspect = (r: Pick<ReturnView, "status">): boolean => r.status === "RECEIVED";

/** Waybill pattern the shipping API accepts (same as the server's tracking number rule). */
const WAYBILL = /^[A-Za-z0-9-]{4,40}$/;

/** A passed EXCHANGE needs the replacement waybill; returns the i18n key of the first problem, or null. */
export function validateExchangeWaybill(carrier: string, trackingNo: string): string | null {
  return carrier.trim() !== "" && WAYBILL.test(trackingNo.trim()) ? null : "sellerOps.returns.exchangeWaybillRequired";
}

/** Returns an i18n key when the reject reason is unusable; null when valid. */
export function validateRejectReason(reason: string): string | null {
  const v = reason.trim();
  if (v.length === 0) return "sellerOps.errors.reasonRequired";
  if (v.length > REASON_MAX) return "sellerOps.errors.reasonTooLong";
  return null;
}

/** Inspection note is optional; only the length cap applies. */
export function validateInspectionNote(note: string): string | null {
  return note.trim().length > NOTE_MAX ? "sellerOps.errors.noteTooLong" : null;
}

/** Reject reasons offered as quick picks; each fills the reason field and stays editable. */
export const REJECT_PRESET_KEYS = [
  "sellerOps.returns.rejectPreset.wornTrace",
  "sellerOps.returns.rejectPreset.tagRemoved",
  "sellerOps.returns.rejectPreset.windowPassed",
  "sellerOps.returns.rejectPreset.other",
] as const;

export const statusKey = (s: ReturnStatus): string => `sellerOps.returns.status.${s}`;

/** Quick reject reasons (prototype s-claim-reject); each maps to sellerOps.reject.preset.<id>. */
export const REJECT_PRESET_IDS = ["wear", "tag", "window", "other"] as const;

/** The reject button stays disabled until the reason passes validation. */
export const canSubmitReject = (reason: string): boolean => validateRejectReason(reason) === null;
