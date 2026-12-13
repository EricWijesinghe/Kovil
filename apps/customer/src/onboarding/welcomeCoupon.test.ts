import { describe, expect, it } from "vitest";
import type { WalletCoupon } from "../api/coupons";
import { WELCOME_COUPON_ID, welcomeCard } from "./welcomeCoupon";

const coupon = (id: string): WalletCoupon => ({
  id, name: "Welcome", funding: "PLATFORM", kind: "PERCENT", valueKrw: null, percent: 20, capKrw: 5000,
  minSpendKrw: 30000, endsAt: "2027-01-07T00:00:00Z", status: "ACTIVE",
});

describe("welcomeCard", () => {
  it("reads the policy terms and expiry of the welcome coupon", () => {
    expect(welcomeCard([coupon("other"), coupon(WELCOME_COUPON_ID)])).toEqual({
      percent: 20, capKrw: 5000, minSpendKrw: 30000, endsAt: "2027-01-07T00:00:00Z",
    });
  });

  it("is undefined when the wallet does not hold it", () => {
    expect(welcomeCard([coupon("other")])).toBeUndefined();
  });
});
