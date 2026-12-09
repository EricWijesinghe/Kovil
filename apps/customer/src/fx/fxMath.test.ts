import { describe, expect, it } from "vitest";
import { fxPriceLines, parseFxRates } from "./fxMath";

describe("parseFxRates", () => {
  it("keeps whitelisted currencies with positive numeric rates", () => {
    expect(parseFxRates({ rates: { USD: "1400", JPY: 9, XYZ: 1, EUR: "-2", GBP: "abc" } })).toEqual({ USD: 1400, JPY: 9 });
  });

  it("returns empty on a malformed body", () => {
    expect(parseFxRates(null)).toEqual({});
    expect(parseFxRates({ rates: "x" })).toEqual({});
  });
});

describe("fxPriceLines", () => {
  const rates = { USD: 1000, JPY: 10 };

  it("card shows only the chosen currency", () => {
    expect(fxPriceLines(10_000, "USD", rates, "en-US", false)).toEqual(["$10.00"]);
  });

  it("detail shows chosen then USD", () => {
    expect(fxPriceLines(10_000, "JPY", rates, "en-US", true)).toEqual(["¥1,000", "$10.00"]);
  });

  it("detail with USD chosen shows a single line", () => {
    expect(fxPriceLines(10_000, "USD", rates, "en-US", true)).toEqual(["$10.00"]);
  });

  it("drops lines with no rate instead of blocking", () => {
    expect(fxPriceLines(10_000, "EUR", rates, "en-US", true)).toEqual(["$10.00"]);
    expect(fxPriceLines(10_000, "EUR", {}, "en-US", true)).toEqual([]);
  });
});
