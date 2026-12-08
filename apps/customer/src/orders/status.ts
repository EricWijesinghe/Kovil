import type { Order, Shipment } from "../api/commerceTypes";

/** Cancel is allowed only before any seller ships (P3: full-amount cancel, pre-shipment only). */
export function canCancel(order: Pick<Order, "status" | "sellers">): boolean {
  return order.status === "PAID" && order.sellers.every((s) => s.status === "PAID" || s.status === "PREPARING");
}

/** Paid-order sub-state for the detail copy: before the seller confirms, or while packing. */
export function paidPhase(order: Pick<Order, "status" | "sellers">): "paid" | "preparing" | null {
  if (order.status !== "PAID") return null;
  if (order.sellers.some((s) => s.status === "PREPARING")) return "preparing";
  return order.sellers.every((s) => s.status === "PAID") ? "paid" : null;
}

/** Tracking line for a seller split; the key is resolved by the caller's i18n function. */
export function shipmentLabel(shipment: Shipment | null, t: (key: string, args?: Record<string, string | number>) => string): string {
  return shipment ? t("order.tracking", { carrier: shipment.carrierCode, trackingNo: shipment.trackingNo }) : t("order.notShipped");
}

/** Problem-with-order entry: paid orders (pre-ship) and any delivered seller split. Eligibility is re-checked on the return screen. */
export function canStartClaim(order: Pick<Order, "status" | "sellers">): boolean {
  return order.status === "PAID" || order.sellers.some((s) => s.status === "DELIVERED");
}
