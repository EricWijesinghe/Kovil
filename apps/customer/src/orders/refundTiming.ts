import { businessDaysBetween } from "./status";

/** Kovil help unlocks once the bank has had this many business days (c-refund-missing). */
export const HELP_AFTER_BUSINESS_DAYS = 10;

/** Mirrors ShippingPolicy.DEFAULT_AUTO_CONFIRM_DAYS (kovil.shipping.auto-confirm-days). */
export const AUTO_CONFIRM_DAYS = 7;

const DAY_MS = 24 * 60 * 60 * 1000;

/** When a delivered seller order auto-confirms: delivery plus the window. */
export function autoConfirmAt(deliveredAt: string): Date {
  return new Date(new Date(deliveredAt).getTime() + AUTO_CONFIRM_DAYS * DAY_MS);
}

/** Short calendar date for notices, in the device locale. */
export function shortDate(value: string | Date): string {
  return new Date(value).toLocaleDateString(undefined, { month: "short", day: "numeric" });
}

/** Business days the bank has had the refund so far, counted from the cancel time. */
export function refundWaitDays(cancelledAt: string, now: Date): number {
  return businessDaysBetween(new Date(cancelledAt), now);
}

/** Kovil's "get help" unlocks only after the bank waiting window. */
export function refundHelpOpen(cancelledAt: string, now: Date): boolean {
  return refundWaitDays(cancelledAt, now) >= HELP_AFTER_BUSINESS_DAYS;
}
