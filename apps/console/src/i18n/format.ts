import { LOCALE } from "./useT";

/** Money is integer KRW (ADR-029); display only. */
export const formatKrw = (amount: number): string =>
  new Intl.NumberFormat(LOCALE, { style: "currency", currency: "KRW", maximumFractionDigits: 0 }).format(amount);
