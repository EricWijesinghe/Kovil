import { describe, expect, it } from "vitest";
import type { WalletCoupon } from "../api/coupons";
import { toggleCoupon, usableCoupons } from "./couponMath";

const base: WalletCoupon = {
  id: "a", name: "A", funding: "PLATFORM", kind: "FIXED", valueKrw: 1000, percent: null, capKrw: null,
  minSpendKrw: 0, endsAt: "2027-01-01T00:00:00Z", status: "ACTIVE",
};
const coupon = (over: Partial<WalletCoupon>) => ({ ...base, ...over });

describe("usableCoupons", () => {
  it("drops paused and expired coupons", () => {
    const now = new Date("2026-12-07T00:00:00Z");
    const list = [
      coupon({ id: "ok" }),
      coupon({ id: "paused", status: "PAUSED" }),
      coupon({ id: "old", endsAt: "2026-01-01T00:00:00Z" }),
    ];
    expect(usableCoupons(list, now).map((c) => c.id)).toEqual(["ok"]);
  });
});

describe("toggleCoupon", () => {
  const platformB = coupon({ id: "pb", funding: "PLATFORM" });
  const sellerS = coupon({ id: "s", funding: "SELLER" });
  const all = [base, platformB, sellerS];

  it("keeps one platform and one seller coupon", () => {
    const picked = toggleCoupon(toggleCoupon([], base, all), sellerS, all);
    expect(picked).toEqual(["a", "s"]);
    expect(toggleCoupon(picked, platformB, all)).toEqual(["s", "pb"]);
  });

  it("deselects a selected coupon", () => {
    expect(toggleCoupon(["a"], base, all)).toEqual([]);
  });
});
