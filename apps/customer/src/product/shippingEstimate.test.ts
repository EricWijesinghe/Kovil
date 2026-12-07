import { describe, expect, it } from "vitest";
import { FREE_SHIPPING_KRW, STANDARD_FEE_KRW, shippingEstimate } from "./shippingEstimate";

describe("shippingEstimate", () => {
  it("charges the standard fee below the free threshold", () => {
    expect(shippingEstimate(FREE_SHIPPING_KRW - 1)).toMatchObject({ feeKrw: STANDARD_FEE_KRW, free: false });
  });

  it("waives the fee at the threshold", () => {
    expect(shippingEstimate(FREE_SHIPPING_KRW)).toMatchObject({ feeKrw: 0, free: true });
  });
});
