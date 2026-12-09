/** Currencies a customer can pick for the second price line. Must match the server whitelist (system/fx). */
export const DISPLAY_CURRENCIES = ["USD", "JPY", "CNY", "EUR", "GBP", "THB", "VND"] as const;
export type DisplayCurrency = (typeof DISPLAY_CURRENCIES)[number];

/** KRW per one unit of each currency. Missing key means no rate: the line is left out, checkout never waits on FX. */
export type FxRates = Partial<Record<DisplayCurrency, number>>;

const isDisplayCurrency = (c: string): c is DisplayCurrency => (DISPLAY_CURRENCIES as readonly string[]).includes(c);

/** Pure: GET /v1/fx/rates body ({ rates: { USD: "1408.12" } }). Drops unknown currencies and non-positive rates. */
export function parseFxRates(raw: unknown): FxRates {
  const rates = (raw as { rates?: unknown } | null | undefined)?.rates;
  if (!rates || typeof rates !== "object") return {};
  const out: FxRates = {};
  for (const [code, value] of Object.entries(rates)) {
    const n = typeof value === "number" ? value : Number(value);
    if (isDisplayCurrency(code) && Number.isFinite(n) && n > 0) out[code] = n;
  }
  return out;
}

/** Formats krw converted into one currency, or null when there is no rate for it. */
export function formatInCurrency(krw: number, currency: DisplayCurrency, rates: FxRates, locale: string): string | null {
  const rate = rates[currency];
  if (rate === undefined) return null;
  return new Intl.NumberFormat(locale, { style: "currency", currency }).format(krw / rate);
}

/**
 * Lines under the KRW price. Cards (detail false): the chosen currency only. Detail: chosen currency,
 * then USD unless the chosen currency already is USD. KRW itself is rendered by the caller.
 */
export function fxPriceLines(
  krw: number, chosen: DisplayCurrency, rates: FxRates, locale: string, detail: boolean,
): string[] {
  const codes: DisplayCurrency[] = detail && chosen !== "USD" ? [chosen, "USD"] : [chosen];
  return codes.flatMap((c) => {
    const line = formatInCurrency(krw, c, rates, locale);
    return line === null ? [] : [line];
  });
}
