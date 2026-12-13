import { describe, expect, it } from "vitest";
import { type CouponForm, canStopCoupon, endsAtFromStart, HIGH_DISCOUNT_PERCENT, isHighDiscount, parseUserIds, toCreateRequest, usageLine, validateCouponForm } from "./couponRules";

const valid: CouponForm = {
  name: "Spring", code: "", audience: "ALL", sellerUserId: "", kind: "FIXED", value: "3000",
  percent: "", cap: "", minSpend: "", startsAt: "2026-12-01T00:00", endsAt: "2026-12-31T00:00",
  perUserLimit: "", totalQuota: "",
};

describe("validateCouponForm", () => {
  it("accepts a plain fixed platform coupon", () => {
    expect(validateCouponForm(valid)).toEqual([]);
  });

  it("requires a seller id for the seller audience and a percent in 1..100", () => {
    expect(validateCouponForm({ ...valid, audience: "SELLER" })).toContain("sellerUserId");
    expect(validateCouponForm({ ...valid, audience: "SELLER", sellerUserId: "7" })).toEqual([]);
    expect(validateCouponForm({ ...valid, kind: "PERCENT", value: "", percent: "101" })).toContain("percent");
  });

  it("rejects an end before the start", () => {
    expect(validateCouponForm({ ...valid, endsAt: "2026-11-01T00:00" })).toContain("dates");
  });
});

describe("toCreateRequest audience", () => {
  it("is always KOVIL-funded and sends the seller only for the seller audience", () => {
    expect(toCreateRequest(valid)).toMatchObject({ funding: "PLATFORM", audience: "ALL" });
    expect(toCreateRequest(valid)).not.toHaveProperty("sellerUserId");
    expect(toCreateRequest({ ...valid, audience: "SELLER", sellerUserId: "7" })).toMatchObject({ audience: "SELLER", sellerUserId: 7 });
    expect(toCreateRequest({ ...valid, audience: "SURVEY_COMPLETE", sellerUserId: "7" })).not.toHaveProperty("sellerUserId");
  });
});

describe("usageLine", () => {
  it("shows used count with its share of issued, like 1,477 (18%)", () => {
    expect(usageLine(1477, 8214)).toBe("1,477 (18%)");
    expect(usageLine(0, 0)).toBe("0");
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
