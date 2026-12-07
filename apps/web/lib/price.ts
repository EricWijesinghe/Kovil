// Money is integer KRW (ADR-029); display only, never parsed back.
export function formatKrw(amountKrw: number, locale: string): string {
  return new Intl.NumberFormat(locale, { style: "currency", currency: "KRW", maximumFractionDigits: 0 }).format(
    amountKrw,
  );
}
