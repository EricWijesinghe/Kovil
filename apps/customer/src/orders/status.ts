import type { Order, Shipment } from "../api/commerceTypes";
import { carrierName } from "../shipping/carriers";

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

/** Tracking line for a seller split, with the English carrier name. */
export function shipmentLabel(shipment: Shipment | null, t: (key: string, args?: Record<string, string | number>) => string): string {
  return shipment ? t("order.tracking", { carrier: carrierName(shipment.carrierCode, t), trackingNo: shipment.trackingNo }) : t("order.notShipped");
}

/** A paid seller split past its dispatch deadline with no tracking: buyer was told, cancel and chat are offered. */
export function isShipDelayed(seller: { status: string; shipDelayed?: boolean }): boolean {
  return seller.shipDelayed === true && (seller.status === "PAID" || seller.status === "PREPARING");
}

/** Problem-with-order entry: paid orders (pre-ship) and any delivered seller split. Eligibility is re-checked on the return screen. */
export function canStartClaim(order: Pick<Order, "status" | "sellers">): boolean {
  return order.status === "PAID" || order.sellers.some((s) => s.status === "DELIVERED");
}

/** Reason the seller sent with a sold-out cancel (backend OrderService.SOLD_OUT_REASON). */
export const SOLD_OUT_REASON = "SELLER_SOLD_OUT";

export function isSoldOut(order: Pick<Order, "status" | "cancelReason">): boolean {
  return order.status === "CANCELLED" && order.cancelReason === SOLD_OUT_REASON;
}

/** Dispatch deadline: 2 business days after payment (spec: shipping deadline default). */
export const DISPATCH_BUSINESS_DAYS = 2;

/** Date `days` Mon–Fri days after `from` (UTC calendar days, same basis as businessDaysBetween). */
export function addBusinessDays(from: Date, days: number): Date {
  const cursor = new Date(Date.UTC(from.getUTCFullYear(), from.getUTCMonth(), from.getUTCDate()));
  let left = days;
  while (left > 0) {
    cursor.setUTCDate(cursor.getUTCDate() + 1);
    const weekday = cursor.getUTCDay();
    if (weekday !== 0 && weekday !== 6) left -= 1;
  }
  return cursor;
}

/** Mon–Fri days after `from` up to and including `to` (UTC calendar days). shortcut: public holidays are not modelled, upgrade with a holiday calendar. */
export function businessDaysBetween(from: Date, to: Date): number {
  const cursor = new Date(Date.UTC(from.getUTCFullYear(), from.getUTCMonth(), from.getUTCDate()));
  const end = Date.UTC(to.getUTCFullYear(), to.getUTCMonth(), to.getUTCDate());
  let count = 0;
  while (cursor.getTime() < end) {
    cursor.setUTCDate(cursor.getUTCDate() + 1);
    const weekday = cursor.getUTCDay();
    if (weekday !== 0 && weekday !== 6) count += 1;
  }
  return count;
}
