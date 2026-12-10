import { describe, expect, it } from "vitest";
import { checkoutDiscountRows, checkoutShipping, payableBeforePoints, recheckOutcome, summaryTotal } from "./checkoutMath";

describe("checkoutShipping", () => {
  it("sums each seller group's server-quoted fee", () => {
    const sellers = [{ shippingKrw: 3_000 }, { shippingKrw: 0 }, { shippingKrw: 3_000 }];
    expect(checkoutShipping(sellers)).toBe(6_000);
  });

  it("is zero for an empty cart", () => {
    expect(checkoutShipping([])).toBe(0);
  });
});

describe("recheckOutcome", () => {
  it.each([
    [undefined, "READY"],
    ["OUT_OF_STOCK", "STOCK_CHANGED"],
    ["COUPON_INVALID", "COUPON_CHANGED"],
    ["COUPON_NOT_APPLICABLE", "COUPON_CHANGED"],
    ["PRICE_CHANGED", "PRICE_CHANGED"],
    ["ORDER_STATE_CONFLICT", "UNAVAILABLE"],
  ])("maps %s to %s", (code, outcome) => {
    expect(recheckOutcome(code)).toBe(outcome);
  });
});

describe("payableBeforePoints", () => {
  it("adds shipping after the coupon discount", () => {
    expect(payableBeforePoints(40_000, 5_000, 3_000)).toBe(38_000);
  });

  it("never goes below zero", () => {
    expect(payableBeforePoints(1_000, 5_000, 0)).toBe(0);
  });
});

describe("summaryTotal", () => {
  it("uses the server quote when it has arrived", () => {
    expect(summaryTotal({ totalKrw: 36_000 }, 38_000)).toBe(36_000);
  });

  it("falls back to the local estimate before the quote", () => {
    expect(summaryTotal(null, 38_000)).toBe(38_000);
  });
});

describe("checkoutDiscountRows", () => {
  const base = { discountKrw: 19_980, pointsKrw: 2_400, couponIds: [] };

  it("shows one unsplit coupon row and a points row before the server split arrives", () => {
    expect(checkoutDiscountRows({ ...base } as never)).toEqual([
      { key: "total", krw: 19_980 },
      { key: "points", krw: 2_400 },
    ]);
  });

  it("uses the server split rows, dropping zero rows", () => {
    const split = { ...base, sellerDiscountKrw: 0, platformDiscountKrw: 19_980 };
    expect(checkoutDiscountRows(split as never)).toEqual([
      { key: "platform", krw: 19_980 },
      { key: "points", krw: 2_400 },
    ]);
  });

  it("returns no rows when nothing is discounted or no preview exists", () => {
    expect(checkoutDiscountRows(null)).toEqual([]);
    expect(checkoutDiscountRows({ discountKrw: 0, pointsKrw: 0, couponIds: [] } as never)).toEqual([]);
  });
});
