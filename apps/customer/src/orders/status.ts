import type { Order, Shipment } from "../api/commerceTypes";

export type CancelMode = "instant" | "request" | null;

/**
 * Before the seller confirms (all PAID): instant cancel + refund (C-46).
 * Once any seller is PREPARING: a cancel request that waits for seller approval (C-47). Shipped sellers block cancel.
 */
export function cancelMode(order: Pick<Order, "status" | "sellers">): CancelMode {
  if (order.status !== "PAID") return null;
  if (!order.sellers.every((s) => s.status === "PAID" || s.status === "PREPARING")) return null;
  return order.sellers.some((s) => s.status === "PREPARING") ? "request" : "instant";
}

/** A request is already waiting on the seller; hide the cancel entry point. */
export function cancelRequestPending(order: Pick<Order, "cancelRequest">): boolean {
  return order.cancelRequest?.status === "PENDING";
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
