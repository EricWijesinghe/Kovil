/** KRW per one unit of each currency. Missing key means no rate: the line is left out, checkout never waits on FX. */
export type FxRates = Partial<Record<string, number>>;

/** Pure: GET /v1/fx/rates body ({ rates: { USD: "1408.12" } }). Drops non-positive or non-numeric rates. */
export function parseFxRates(raw: unknown): FxRates {
  const rates = (raw as { rates?: unknown } | null | undefined)?.rates;
  if (!rates || typeof rates !== "object") return {};
  const out: FxRates = {};
  for (const [code, value] of Object.entries(rates)) {
    const n = typeof value === "number" ? value : Number(value);
    if (Number.isFinite(n) && n > 0) out[code] = n;
  }
  return out;
}

/** Formats krw converted into one currency, or null when there is no rate for it. */
export function formatInCurrency(krw: number, currency: string, rates: FxRates, locale: string): string | null {
  const rate = rates[currency];
  if (rate === undefined) return null;
  return new Intl.NumberFormat(locale, { style: "currency", currency }).format(krw / rate);
}

/**
 * Lines under the KRW price (KRW itself is rendered by the caller). Cards: the chosen currency.
 * Detail: the chosen currency, then USD; a currency equal to the chosen one or to KRW is shown once or not at all.
 */
export function fxPriceLines(
  krw: number, chosen: string, rates: FxRates, locale: string, detail: boolean,
): string[] {
  const wanted = detail ? [chosen, "USD"] : [chosen];
  const codes = [...new Set(wanted)].filter((c) => c !== "KRW");
  return codes.flatMap((c) => {
    const line = formatInCurrency(krw, c, rates, locale);
    return line === null ? [] : [line];
  });
}
