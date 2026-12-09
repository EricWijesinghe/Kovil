import type { ReturnKind, ReturnStatus, ReturnView } from "../api/sellerOps";

export const REASON_MAX = 500;
export const NOTE_MAX = 500;

/** Approve and reject are only valid while the return awaits a decision (openapi 409 otherwise). */
export const canDecide = (r: Pick<ReturnView, "status">): boolean => r.status === "REQUESTED";
/** Approved claims wait for the buyer to ship the item back. */
export const awaitsReturn = (r: Pick<ReturnView, "status">): boolean => r.status === "APPROVED";
/** Inspection runs once the seller has received the goods back. */
export const canInspect = (r: Pick<ReturnView, "status">): boolean => r.status === "RECEIVED";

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

export const statusKey = (s: ReturnStatus): string => `sellerOps.returns.status.${s}`;

/** Courier codes accepted for return and exchange shipments (mirrors backend CarrierCode). */
export const RETURN_CARRIERS = ["CJ_LOGISTICS", "HANJIN", "LOTTE", "EPOST", "LOGEN", "KDEXP", "DAESIN", "ILYANG"] as const;

const TRACKING_NO = /^[A-Za-z0-9-]{4,40}$/;

/** Registering the return shipment is open once the claim is approved (APPROVED → PICKUP_SCHEDULED). */
export const canRegisterPickup = (r: Pick<ReturnView, "status">): boolean => r.status === "APPROVED";
/** "Confirm return" is enabled while the return shipment is out (PICKUP_SCHEDULED → RECEIVED). */
export const canConfirmReturn = (r: Pick<ReturnView, "status">): boolean => r.status === "PICKUP_SCHEDULED";

/** Returns an i18n key when the courier or tracking number is unusable; null when valid. */
export function validateShipment(carrier: string | null, trackingNo: string): string | null {
  if (!carrier || !(RETURN_CARRIERS as readonly string[]).includes(carrier)) return "sellerOps.errors.carrierRequired";
  return TRACKING_NO.test(trackingNo.trim()) ? null : "sellerOps.errors.trackingInvalid";
}

/**
 * A passed EXCHANGE must record its exchange shipment; a passed RETURN or a failed inspection needs
 * none. Returns an i18n key when the exchange shipment is missing or invalid.
 */
export function exchangeShipmentProblem(
  kind: ReturnKind,
  passed: boolean,
  carrier: string | null,
  trackingNo: string,
): string | null {
  if (!passed || kind !== "EXCHANGE") return null;
  return validateShipment(carrier, trackingNo) ? "sellerOps.errors.exchangeShipmentRequired" : null;
}
