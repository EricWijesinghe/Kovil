import type { Order } from "../api/commerceTypes";
import { businessDaysBetween } from "./status";

/** Business days after the cancel before the "Request help from Kovil" button opens (c-refund-missing). */
export const HELP_AFTER_BUSINESS_DAYS = 10;
/** Mirrors ShippingPolicy.DEFAULT_AUTO_CONFIRM_DAYS. shortcut: copy only, the server decides the real auto-confirm; sync with the backend default. */
export const AUTO_CONFIRM_DAYS = 7;
const DAY_MS = 86_400_000;

/** Business days since the cancel time (0 until the order carries one). */
export function refundBusinessDays(cancelledAt: string | null | undefined, now: Date): number {
  return cancelledAt ? businessDaysBetween(new Date(cancelledAt), now) : 0;
}

export function isHelpOpen(businessDays: number): boolean {
  return businessDays >= HELP_AFTER_BUSINESS_DAYS;
}

/** The date a delivered seller split is auto-confirmed: delivery plus the confirmation window. */
export function autoConfirmAt(deliveredAt: string): Date {
  return new Date(Date.parse(deliveredAt) + AUTO_CONFIRM_DAYS * DAY_MS);
}

/** Latest delivery time across seller splits, or null when nothing was delivered yet. */
export function latestDeliveredAt(order: Pick<Order, "sellers">): string | null {
  const times = order.sellers
    .map((s) => s.shipment?.deliveredAt)
    .filter((d): d is string => typeof d === "string")
    .map((d) => Date.parse(d));
  return times.length === 0 ? null : new Date(Math.max(...times)).toISOString();
}

/** The certificate exists once the order was cancelled and the PG has settled the refund. */
export function hasCancelCertificate(order: Pick<Order, "status" | "cancelledAt">): boolean {
  return Boolean(order.cancelledAt) && (order.status === "CANCELLED" || order.status === "REFUNDED");
}

/** Buyer-scoped PDF path. Needs the bearer token, so it is fetched by certificate.ts, never opened in a browser. */
export const cancelCertificatePath = (orderId: string) =>
  `/v1/orders/${encodeURIComponent(orderId)}/cancel-certificate`;

/** Shown in Korean Standard Time, where the refund and shipping dates are counted. */
const SEOUL = "Asia/Seoul";

export function formatDay(iso: string | Date, locale: string): string {
  return new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeZone: SEOUL }).format(new Date(iso));
}

export function formatStamp(iso: string | Date, locale: string): string {
  return new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeStyle: "short", timeZone: SEOUL }).format(
    new Date(iso),
  );
}
