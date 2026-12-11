import { describe, expect, it } from "vitest";
import { formatKrw, statValues } from "./summary";

describe("benefits summary", () => {
  it("adds coupon and points into the benefit cost", () => {
    const values = statValues({ couponCostKrw: 8_000, pointsCostKrw: 4_500, commissionRevenueKrw: 120_000 });
    expect(values).toEqual({ cost: "12,500", coupon: "8,000", points: "4,500", commission: "120,000" });
  });

  it("treats missing or non-finite numbers as zero", () => {
    expect(statValues({ couponCostKrw: Number.NaN })).toEqual({ cost: "0", coupon: "0", points: "0", commission: "0" });
    expect(formatKrw(undefined)).toBe("0");
  });
});
