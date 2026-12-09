import { describe, expect, it } from "vitest";
import type { WalletCoupon } from "../api/coupons";
import { couponBlockReason, selectedDiscountKrw } from "./sheetMath";

const base: WalletCoupon = {
  id: "a", name: "A", funding: "PLATFORM", kind: "FIXED", valueKrw: 1000, percent: null, capKrw: null,
  minSpendKrw: 0, endsAt: "2027-01-01T00:00:00Z", status: "ACTIVE",
};
const coupon = (over: Partial<WalletCoupon>) => ({ ...base, ...over });

describe("couponBlockReason", () => {
  it("flags a coupon whose minimum spend is above the subtotal", () => {
    expect(couponBlockReason(coupon({ minSpendKrw: 50000 }), 49999)).toBe("MIN_SPEND");
    expect(couponBlockReason(coupon({ minSpendKrw: 50000 }), 50000)).toBeNull();
  });
});

describe("selectedDiscountKrw", () => {
  it("sums only the selected coupons", () => {
    const list = [coupon({ id: "a", valueKrw: 2000 }), coupon({ id: "b", valueKrw: 3000 })];
    expect(selectedDiscountKrw(list, ["b"], 100000)).toBe(3000);
    expect(selectedDiscountKrw(list, [], 100000)).toBe(0);
  });
});
