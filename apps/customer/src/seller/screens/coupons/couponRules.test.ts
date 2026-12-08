import { describe, expect, it } from "vitest";
import { discountForOrderKrw, parseIds, toCreateRequest, validateSellerCoupon, type SellerCouponForm } from "./couponRules";

const NOW = new Date("2026-12-08T00:00:00Z");
const valid: SellerCouponForm = {
  name: "Winter outer", kind: "FIXED", amount: "5000", maxDiscount: "", minOrder: "50000",
  startsAt: "2026-12-09T00:00:00Z", endsAt: "2026-12-31T00:00:00Z", quantity: "", productIds: "", issuance: "CLAIM",
};

describe("validateSellerCoupon", () => {
  it("accepts a plain fixed coupon", () => {
    expect(validateSellerCoupon(valid, NOW)).toEqual([]);
  });

  it("requires a max discount for percentage coupons", () => {
    expect(validateSellerCoupon({ ...valid, kind: "PERCENT", amount: "20", maxDiscount: "" }, NOW)).toContain("maxDiscount");
    expect(validateSellerCoupon({ ...valid, kind: "PERCENT", amount: "20", maxDiscount: "20000" }, NOW)).toEqual([]);
  });

  it("caps percentage at 100 and rejects a window that ends in the past or before it starts", () => {
    expect(validateSellerCoupon({ ...valid, kind: "PERCENT", amount: "101", maxDiscount: "1" }, NOW)).toContain("amount");
    expect(validateSellerCoupon({ ...valid, endsAt: "2026-12-01T00:00:00Z" }, NOW)).toContain("period");
    expect(validateSellerCoupon({ ...valid, endsAt: "2026-12-09T00:00:00Z" }, NOW)).toContain("period");
  });

  it("requires an issuance method", () => {
    expect(validateSellerCoupon({ ...valid, issuance: null }, NOW)).toContain("issuance");
  });
});

describe("toCreateRequest", () => {
  it("omits blank optional fields instead of sending 0", () => {
    const body = toCreateRequest({ ...valid, minOrder: "", quantity: "" });
    expect(body).not.toHaveProperty("totalQuota");
    expect(body.minOrderKrw).toBe(0);
    expect(body.valueKrw).toBe(5000);
  });

  it("sends percent with its max discount and parsed product ids", () => {
    const body = toCreateRequest({ ...valid, kind: "PERCENT", amount: "20", maxDiscount: "10000", productIds: "101, 102 101", quantity: "50" });
    expect(body).toMatchObject({ percent: 20, maxDiscountKrw: 10000, productIds: ["101", "102"], totalQuota: 50 });
    expect(body).not.toHaveProperty("valueKrw");
  });
});

describe("parseIds", () => {
  it("returns null for any non-positive token and [] for blank", () => {
    expect(parseIds("1 x")).toBeNull();
    expect(parseIds("")).toEqual([]);
  });
});

describe("discountForOrderKrw", () => {
  it("applies the minimum order gate and clips fixed amounts to the order", () => {
    expect(discountForOrderKrw(valid, 40000)).toBe(0);
    expect(discountForOrderKrw({ ...valid, minOrder: "0", amount: "9000" }, 4000)).toBe(4000);
  });

  it("applies percentage up to the max discount", () => {
    const pct = { ...valid, kind: "PERCENT" as const, amount: "20", maxDiscount: "8000", minOrder: "0" };
    expect(discountForOrderKrw(pct, 50000)).toBe(8000);
    expect(discountForOrderKrw({ ...pct, maxDiscount: "20000" }, 50000)).toBe(10000);
  });
});
