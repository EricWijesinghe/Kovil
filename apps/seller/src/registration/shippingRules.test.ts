import { describe, expect, it } from "vitest";
import { EMPTY_SHIPPING, shippingBody, shippingFromOptions, shippingProblem } from "./shippingRules";

describe("shippingProblem", () => {
  it("only checks the custom fee", () => {
    expect(shippingProblem(EMPTY_SHIPPING)).toBeNull();
    expect(shippingProblem({ ...EMPTY_SHIPPING, shippingMode: "free" })).toBeNull();
    expect(shippingProblem({ ...EMPTY_SHIPPING, shippingMode: "custom", shippingFeeKrw: "3500" })).toBeNull();
    expect(shippingProblem({ ...EMPTY_SHIPPING, shippingMode: "custom", shippingFeeKrw: "" })).toBe("fee");
    expect(shippingProblem({ ...EMPTY_SHIPPING, shippingMode: "custom", shippingFeeKrw: "3505" })).toBe("fee");
    expect(shippingProblem({ ...EMPTY_SHIPPING, shippingMode: "custom", shippingFeeKrw: "100010" })).toBe("fee");
  });
});

describe("shippingBody", () => {
  it("maps modes to the API shape with nulls for store defaults", () => {
    expect(shippingBody(EMPTY_SHIPPING)).toEqual({ shipDueDays: null, shippingFeeKrw: null });
    expect(shippingBody({ shipDueDays: "4", shippingMode: "free", shippingFeeKrw: "999" })).toEqual({ shipDueDays: 4, shippingFeeKrw: 0 });
    expect(shippingBody({ shipDueDays: "", shippingMode: "custom", shippingFeeKrw: "5000" })).toEqual({ shipDueDays: null, shippingFeeKrw: 5000 });
  });
});

describe("shippingFromOptions", () => {
  it("round-trips saved options into form state", () => {
    expect(shippingFromOptions(null)).toEqual(EMPTY_SHIPPING);
    expect(shippingFromOptions({ shipDueDays: 5, shippingFeeKrw: 0 })).toEqual({ shipDueDays: "5", shippingMode: "free", shippingFeeKrw: "" });
    expect(shippingFromOptions({ shipDueDays: null, shippingFeeKrw: 4000 })).toEqual({ shipDueDays: "", shippingMode: "custom", shippingFeeKrw: "4000" });
  });
});
