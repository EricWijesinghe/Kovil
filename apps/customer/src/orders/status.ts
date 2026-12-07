import type { Order, Shipment } from "../api/commerceTypes";

/** Cancel is allowed only before any seller ships (P3: full-amount cancel, pre-shipment only). */
export function canCancel(order: Pick<Order, "status" | "sellers">): boolean {
  return order.status === "PAID" && order.sellers.every((s) => s.status === "PAID" || s.status === "PREPARING");
}

/** Tracking line for a seller split; the key is resolved by the caller's i18n function. */
export function shipmentLabel(shipment: Shipment | null, t: (key: string, args?: Record<string, string | number>) => string): string {
  return shipment ? t("order.tracking", { carrier: shipment.carrierCode, trackingNo: shipment.trackingNo }) : t("order.notShipped");
}
