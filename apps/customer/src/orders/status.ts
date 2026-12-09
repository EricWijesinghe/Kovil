import type { Order, Shipment } from "../api/commerceTypes";

/** Instant cancel (C-46): only before the seller confirms. Once preparing starts it becomes a request (C-47). */
export function canCancel(order: Pick<Order, "status" | "sellers">): boolean {
  return order.status === "PAID" && order.sellers.every((s) => s.status === "PAID");
}

/** Cancel request (C-47): single-seller order the seller is preparing, nothing shipped yet. */
export function canRequestCancel(order: Pick<Order, "status" | "sellers">): boolean {
  return (order.status === "PAID" || order.status === "PREPARING") && order.sellers.length === 1 && order.sellers[0]?.status === "PREPARING";
}

/** Paid-order sub-state for the detail copy: before the seller confirms, or while packing. */
export function paidPhase(order: Pick<Order, "status" | "sellers">): "paid" | "preparing" | null {
  if (order.status !== "PAID" && order.status !== "PREPARING") return null;
  if (order.sellers.some((s) => s.status === "PREPARING")) return "preparing";
  return order.status === "PAID" && order.sellers.every((s) => s.status === "PAID") ? "paid" : null;
}

/** Dispatch deadline after payment, in days. Mirrors the backend TrackingAnomaly.DISPATCH_DEADLINE (2 days). */
export const SHIP_BY_DAYS = 2;

/** Formats an ISO instant for the cancel notices; falls back to the raw text when unparsable. */
export function formatWhen(iso: string | null | undefined): string {
  const ms = iso ? Date.parse(iso) : Number.NaN;
  if (Number.isNaN(ms)) return iso ?? "";
  return new Date(ms).toLocaleString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
}

/** Ship-by instant for the payment-complete screen; null when the order has no payment time yet. */
export function shipByDate(paidAt: string | null | undefined): Date | null {
  if (!paidAt) return null;
  const ms = Date.parse(paidAt);
  return Number.isNaN(ms) ? null : new Date(ms + SHIP_BY_DAYS * 24 * 60 * 60 * 1000);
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
