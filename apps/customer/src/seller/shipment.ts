import type { OrderItem, SellerOrder } from "../api/commerceTypes";

// Mirrors ShipmentRequest pattern in openapi.yaml (carrier registry code; tracking number).
const CARRIER = /^[a-z0-9_]{2,32}$/;
const TRACKING = /^[A-Za-z0-9-]{4,40}$/;

export interface ShipmentDraft {
  carrierCode: string;
  trackingNo: string;
}

/** Returns an i18n key per invalid field; empty object when the draft is valid. */
export function validateShipment(d: ShipmentDraft): Partial<Record<keyof ShipmentDraft, string>> {
  const errors: Partial<Record<keyof ShipmentDraft, string>> = {};
  if (!CARRIER.test(d.carrierCode.trim())) errors.carrierCode = "order.errorCarrier";
  if (!TRACKING.test(d.trackingNo.trim())) errors.trackingNo = "order.errorTracking";
  return errors;
}

/** Warn this long before a dispatch deadline; mirrors ShipDeadline.WARN_BEFORE on the server. */
export const SHIP_WARN_MS = 24 * 60 * 60 * 1000;

export type DeadlineState = "overdue" | "soon" | null;

/** Dispatch-deadline state of a seller group at `nowMs`; null when no deadline or not yet near. */
export function deadlineState(shipDueAt: string | null | undefined, nowMs: number): DeadlineState {
  if (!shipDueAt) return null;
  const due = Date.parse(shipDueAt);
  if (Number.isNaN(due)) return null;
  if (nowMs >= due) return "overdue";
  return nowMs >= due - SHIP_WARN_MS ? "soon" : null;
}

/** Seller actions are allowed only before shipment (PAID to PREPARING to SHIPPED). */
export const canMarkPreparing = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID";
export const canMarkShipped = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID" || o.status === "PREPARING";

/** An item can ship on its own waybill once the group is PREPARING and the item has no waybill yet. */
export const canMarkItemShipped = (o: Pick<SellerOrder, "status">, item: Pick<OrderItem, "shipment">): boolean =>
  o.status === "PREPARING" && item.shipment === null;
