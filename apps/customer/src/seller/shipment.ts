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

/** Seller actions are allowed only before shipment (PAID to PREPARING to SHIPPED). */
export const canMarkPreparing = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID";
export const canMarkShipped = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID" || o.status === "PREPARING";

/** Sold out is possible until the item ships (the server refuses a shipped split). */
export const canMarkSoldOut = (o: Pick<SellerOrder, "status">): boolean => canMarkShipped(o);

/** An item can ship on its own waybill once the group is PREPARING and the item has no waybill yet. */
export const canMarkItemShipped = (o: Pick<SellerOrder, "status">, item: Pick<OrderItem, "shipment">): boolean =>
  o.status === "PREPARING" && item.shipment === null;
