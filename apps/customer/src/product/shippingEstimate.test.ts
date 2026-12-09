import { describe, expect, it } from "vitest";
import { shippingEstimate } from "./shippingEstimate";

describe("shippingEstimate", () => {
  it("shows the server fee as is", () => {
    expect(shippingEstimate(3_000)).toMatchObject({ feeKrw: 3_000, free: false });
  });

  it("is free when the server quotes zero", () => {
    expect(shippingEstimate(0)).toMatchObject({ feeKrw: 0, free: true });
  });
});
