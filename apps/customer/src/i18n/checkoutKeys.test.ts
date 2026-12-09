import { describe, expect, it } from "vitest";
import { BUILTIN, loadRouteDict } from "./builtin";
import { translate, type Dict, type Locale } from "./resolve";

/** Shared keys: in the eager home dictionary, so they resolve without a route load. */
const EAGER_KEYS = [
  "payment.methodTitle",
  "payment.trust.line",
  "pdp.overseasCard",
  "payment.notice.overseasTitle",
  "payment.notice.threeDs",
  "points.redeem.left",
  "points.redeem.usedAll",
];

/** Checkout-route keys: loaded by the checkout and resume screens. */
const CHECKOUT_KEYS = [
  "payment.method.overseasCard",
  "payment.method.koreanCard",
  "payment.pgFee",
  "payment.lastUsed",
  "payment.refundSameMethod",
  "payment.notice.krwCharge",
  "payment.notice.krwRefund",
  "points.redeem.title",
  "points.redeem.useAll",
  "points.redeem.minError",
  "checkout.seller.shipping",
  "resume.outcome.STOCK_CHANGED",
];

async function withRoute(route: "checkout" | "seller", locale: Locale): Promise<Partial<Record<Locale, Dict>>> {
  const extra = await loadRouteDict(route, locale);
  return { ...BUILTIN, [locale]: { ...BUILTIN[locale], ...extra } };
}

describe("checkout i18n wiring", () => {
  for (const locale of ["en", "ko"] as const) {
    it(`resolves eager keys in ${locale}`, () => {
      for (const key of EAGER_KEYS) expect(translate(BUILTIN, locale, key), key).not.toBe(key);
    });

    it(`resolves checkout route keys in ${locale} once the route loads`, async () => {
      const dicts = await withRoute("checkout", locale);
      for (const key of CHECKOUT_KEYS) expect(translate(dicts, locale, key), key).not.toBe(key);
    });
  }

  it("keeps checkout keys out of the eager dictionary", () => {
    expect(translate(BUILTIN, "en", "payment.method.overseasCard")).toBe("payment.method.overseasCard");
  });

  it("interpolates the points left line", () => {
    expect(translate(BUILTIN, "en", "points.redeem.left", { points: "2,400", left: "0" })).toBe("2,400P will be used · 0P left");
  });

  it("loads the seller route keys in en", async () => {
    const dicts = await withRoute("seller", "en");
    const sample = Object.keys(await loadRouteDict("seller", "en"))[0] ?? "";
    expect(sample).not.toBe("");
    expect(translate(dicts, "en", sample)).not.toBe(sample);
  });
});
