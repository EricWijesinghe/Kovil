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

/** Reason the seller sent with a sold-out cancel (backend OrderService.SOLD_OUT_REASON). */
export const SOLD_OUT_REASON = "SELLER_SOLD_OUT";

export function isSoldOut(order: Pick<Order, "status" | "cancelReason">): boolean {
  return order.status === "CANCELLED" && order.cancelReason === SOLD_OUT_REASON;
}

/** Refund help opens after this many business days from cancellation (c-refund-missing). */
export const HELP_AFTER_BUSINESS_DAYS = 10;
/** Purchase auto-confirms this many days after delivery (backend ShippingPolicy default). */
export const AUTO_CONFIRM_DAYS = 7;
const DAY_MS = 86_400_000;

/** Date a delivered purchase auto-confirms, or null before delivery. */
export function autoConfirmDate(deliveredAt: string | null | undefined): Date | null {
  return deliveredAt ? new Date(new Date(deliveredAt).getTime() + AUTO_CONFIRM_DAYS * DAY_MS) : null;
}

/** Business days counted from the cancel time (order creation only when no cancel time is known) and whether help is open. */
export function refundHelpState(order: Pick<Order, "createdAt" | "cancelledAt">, now: Date): { days: number; helpOpen: boolean } {
  const days = businessDaysBetween(new Date(order.cancelledAt ?? order.createdAt), now);
  return { days, helpOpen: days >= HELP_AFTER_BUSINESS_DAYS };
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
