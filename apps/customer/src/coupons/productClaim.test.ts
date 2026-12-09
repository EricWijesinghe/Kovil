import { describe, expect, it } from "vitest";
import type { ProductCoupon } from "../api/coupons";
import { unclaimed } from "./productClaim";

const coupon = (id: string, claimed = false): ProductCoupon =>
  ({
    id,
    kind: "FIXED",
    valueKrw: 1000,
    minSpendKrw: 0,
    endsAt: "2027-01-01T00:00:00Z",
    claimed,
  }) as ProductCoupon;

describe("unclaimed", () => {
  it("skips coupons already received, from the server or this session", () => {
    const coupons = [coupon("a"), coupon("b", true), coupon("c"), coupon("d")];
    expect(unclaimed(coupons, ["c"]).map((c) => c.id)).toEqual(["a", "d"]);
  });

  it("is empty when everything is received", () => {
    expect(unclaimed([coupon("a", true)], [])).toEqual([]);
  });
});
