import { describe, expect, it } from "vitest";
import { checkoutShipping, recheckOutcome } from "./checkoutMath";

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
