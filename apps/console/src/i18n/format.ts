import { LOCALE } from "./useT";

/** Money is integer KRW (ADR-029); display only. */
export const formatKrw = (amount: number): string =>
  new Intl.NumberFormat(LOCALE, { style: "currency", currency: "KRW", maximumFractionDigits: 0 }).format(amount);

/** Finance timestamps are shown in Asia/Seoul, the settlement day boundary (ADR-029 display only). */
export const formatDateTime = (iso: string): string =>
  new Intl.DateTimeFormat(LOCALE, { dateStyle: "medium", timeStyle: "short", timeZone: "Asia/Seoul" }).format(new Date(iso));
