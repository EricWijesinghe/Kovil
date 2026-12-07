// Money is integer KRW (ADR-029); display only, never parsed back.
export function formatKrw(amountKrw: number, locale: string): string {
  const format = new Intl.NumberFormat(locale, {
    style: "currency",
    currency: "KRW",
    currencyDisplay: "symbol",
    maximumFractionDigits: 0,
  });
  return format.format(amountKrw);
}
