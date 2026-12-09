import { describe, expect, it } from "vitest";
import { type CouponForm, canStopCoupon, endsAtFromStart, HIGH_DISCOUNT_PERCENT, isHighDiscount, parseUserIds, toCreateRequest, validateCouponForm } from "./couponRules";

const valid: CouponForm = {
  name: "Spring", code: "", funding: "PLATFORM", sellerUserId: "", kind: "FIXED", value: "3000",
  percent: "", cap: "", minSpend: "", startsAt: "2026-12-01T00:00", endsAt: "2026-12-31T00:00",
  perUserLimit: "", totalQuota: "",
};

describe("validateCouponForm", () => {
  it("accepts a plain fixed platform coupon", () => {
    expect(validateCouponForm(valid)).toEqual([]);
  });

  it("requires a seller id for seller funding and a percent in 1..100", () => {
    expect(validateCouponForm({ ...valid, funding: "SELLER" })).toContain("sellerUserId");
    expect(validateCouponForm({ ...valid, kind: "PERCENT", value: "", percent: "101" })).toContain("percent");
  });

  it("rejects an end before the start", () => {
    expect(validateCouponForm({ ...valid, endsAt: "2026-11-01T00:00" })).toContain("dates");
  });
});

describe("toCreateRequest", () => {
  it("omits blank optional fields and uppercases the code", () => {
    const body = toCreateRequest({ ...valid, code: " spring25 " });
    expect(body.code).toBe("SPRING25");
    expect(body.valueKrw).toBe(3000);
    expect(body).not.toHaveProperty("totalQuota");
    expect(body).not.toHaveProperty("capKrw");
  });
});

describe("parseUserIds", () => {
  it("splits on commas and whitespace and dedupes", () => {
    expect(parseUserIds("1, 2 2,3")).toEqual([1, 2, 3]);
  });

  it("returns null for any non-numeric token", () => {
    expect(parseUserIds("1, abc")).toBeNull();
    expect(parseUserIds("   ")).toBeNull();
  });
});

describe("canStopCoupon", () => {
  it("offers stop for live seller coupons only", () => {
    expect(canStopCoupon({ funding: "SELLER", status: "ACTIVE" })).toBe(true);
    expect(canStopCoupon({ funding: "SELLER", status: "PAUSED" })).toBe(true);
    expect(canStopCoupon({ funding: "PLATFORM", status: "ACTIVE" })).toBe(false);
    expect(canStopCoupon({ funding: "SELLER", status: "STOPPED" })).toBe(false);
  });
});

describe("isHighDiscount", () => {
  it("flags percentage coupons strictly above the threshold only", () => {
    expect(HIGH_DISCOUNT_PERCENT).toBe(70);
    expect(isHighDiscount("PERCENT", 71)).toBe(true);
    expect(isHighDiscount("PERCENT", 70)).toBe(false);
  });

  it("never flags fixed amounts or missing rates", () => {
    expect(isHighDiscount("FIXED", 90)).toBe(false);
    expect(isHighDiscount("PERCENT", null)).toBe(false);
  });
});

describe("endsAtFromStart (relative period, A-11)", () => {
  it("adds whole days to the start and keeps the datetime-local shape", () => {
    expect(endsAtFromStart("2027-01-10T09:30", 30)).toBe("2027-02-09T09:30");
  });

  it("returns blank for an unparseable start so validation reports dates", () => {
    expect(endsAtFromStart("", 30)).toBe("");
    expect(validateCouponForm({ ...valid, startsAt: "", endsAt: endsAtFromStart("", 30) })).toContain("dates");
  });
});
