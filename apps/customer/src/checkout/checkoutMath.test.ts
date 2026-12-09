import { describe, expect, it } from "vitest";
import { checkoutShipping, payableBeforePoints, recheckOutcome, summaryTotal } from "./checkoutMath";

describe("checkoutShipping", () => {
  it("sums each seller group's fee, free above the threshold", () => {
    const sellers = [{ subtotalKrw: 20_000 }, { subtotalKrw: 90_000 }, { subtotalKrw: 5_000 }];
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
