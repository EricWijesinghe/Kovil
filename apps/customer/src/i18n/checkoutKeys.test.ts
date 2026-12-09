import { describe, expect, it } from "vitest";
import { BUILTIN } from "./builtin";
import { translate } from "./resolve";

/** Keys the checkout, points, overseas-card notice and product card render. Each must resolve in en and ko, not echo the key. */
const CHECKOUT_KEYS = [
  "payment.method.overseasCard",
  "payment.method.koreanCard",
  "payment.pgFee",
  "payment.lastUsed",
  "payment.refundSameMethod",
  "payment.methodTitle",
  "payment.notice.overseasTitle",
  "payment.notice.krwCharge",
  "payment.notice.krwRefund",
  "payment.notice.threeDs",
  "points.redeem.title",
  "points.redeem.left",
  "points.redeem.usedAll",
  "points.redeem.useAll",
  "points.redeem.minError",
  "checkout.seller.shipping",
  "pdp.overseasCard",
];

describe("checkout i18n wiring", () => {
  for (const locale of ["en", "ko"] as const) {
    it(`resolves every checkout key in ${locale}`, () => {
      
      for (const key of CHECKOUT_KEYS) {
        expect(translate(BUILTIN, locale, key), key).not.toBe(key);
      }
    });
  }

  it("interpolates the points left line", () => {
    const text = translate(BUILTIN, "en", "points.redeem.left", { points: "2,400", left: "0" });
    expect(text).toBe("2,400P will be used · 0P left");
  });
});
