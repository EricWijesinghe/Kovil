import { LOCALE } from "./useT";

/** Money is integer KRW (ADR-029); display only. */
export const formatKrw = (amount: number): string =>
  new Intl.NumberFormat(LOCALE, { style: "currency", currency: "KRW", maximumFractionDigits: 0 }).format(amount);

/** Date and time in the viewer locale (KST values come from the server as ISO instants). */
export const formatDateTime = (iso: string): string =>
  new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeStyle: "short" }).format(new Date(iso));
