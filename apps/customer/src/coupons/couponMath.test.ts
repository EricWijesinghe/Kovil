import { describe, expect, it } from "vitest";
import type { WalletCoupon } from "../api/coupons";
import {
  claimErrorKey, couponDiscountKrw, discountLines, expiryChipDays, filterByState, filterWallet, pickBestCombo, toggleCoupon, usableCoupons,
} from "./couponMath";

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

describe("pickBestCombo", () => {
  const pct = (over: Partial<WalletCoupon>) => coupon({ kind: "PERCENT", valueKrw: null, percent: 10, capKrw: null, ...over });

  it("picks the largest discount per funding and returns platform before seller", () => {
    const list = [
      coupon({ id: "seller5k", funding: "SELLER", valueKrw: 5000 }),
      pct({ id: "platform20", funding: "PLATFORM", percent: 20, capKrw: 20000 }),
      coupon({ id: "platform3k", funding: "PLATFORM", valueKrw: 3000 }),
      pct({ id: "seller10", funding: "SELLER", percent: 10, capKrw: 10000 }),
    ];
    expect(pickBestCombo(list, 100000)).toEqual(["platform20", "seller10"]);
  });

  it("skips coupons whose minimum spend is not met", () => {
    const list = [coupon({ id: "big", valueKrw: 9000, minSpendKrw: 50000 }), coupon({ id: "small", valueKrw: 1000 })];
    expect(pickBestCombo(list, 30000)).toEqual(["small"]);
  });
});

describe("couponDiscountKrw", () => {
  it("caps a percent coupon at its cap and never exceeds the subtotal", () => {
    const c = coupon({ kind: "PERCENT", valueKrw: null, percent: 20, capKrw: 20000 });
    expect(couponDiscountKrw(c, 200000)).toBe(20000);
    expect(couponDiscountKrw(coupon({ valueKrw: 5000 }), 3000)).toBe(3000);
  });
});

describe("discountLines", () => {
  it("returns store, Kovil, points rows in fixed order and drops zero rows", () => {
    expect(discountLines({ pointsKrw: 2400, platformKrw: 19980, sellerKrw: 0 })).toEqual([
      { key: "platform", krw: 19980 },
      { key: "points", krw: 2400 },
    ]);
    expect(discountLines({ pointsKrw: 0, platformKrw: 1000, sellerKrw: 3000 }).map((r) => r.key)).toEqual(["seller", "platform"]);
  });
});

describe("filterWallet", () => {
  it("splits the wallet into Kovil (platform) and Store (seller) tabs", () => {
    const list = [coupon({ id: "k" }), coupon({ id: "s", funding: "SELLER" })];
    expect(filterWallet(list, "ALL").map((c) => c.id)).toEqual(["k", "s"]);
    expect(filterWallet(list, "KOVIL").map((c) => c.id)).toEqual(["k"]);
    expect(filterWallet(list, "STORE").map((c) => c.id)).toEqual(["s"]);
  });
});

describe("expiryChipDays", () => {
  const now = new Date("2026-12-10T00:00:00Z");

  it("shows D-3 at three days and D-1 under a day", () => {
    expect(expiryChipDays("2026-12-13T00:00:00Z", now)).toBe(3);
    expect(expiryChipDays("2026-12-10T12:00:00Z", now)).toBe(1);
  });

  it("hides the chip beyond three days or after expiry", () => {
    expect(expiryChipDays("2026-12-14T00:00:00Z", now)).toBeNull();
    expect(expiryChipDays("2026-12-09T00:00:00Z", now)).toBeNull();
  });
});

describe("filterByState", () => {
  const now = new Date("2026-06-01T00:00:00Z");
  const make = (id: string, status: WalletCoupon["status"], endsAt = "2026-07-01T00:00:00Z") =>
    ({ id, status, endsAt, funding: "PLATFORM", name: id, kind: "FIXED", valueKrw: 1000, percent: null, capKrw: null, minSpendKrw: 0 }) as WalletCoupon;
  const coupons = [make("a", "ACTIVE"), make("b", "PAUSED"), make("c", "USED"), make("d", "EXPIRED"), make("e", "ACTIVE", "2026-05-01T00:00:00Z")];

  it("keeps live, unused coupons under AVAILABLE, including paused ones", () => {
    expect(filterByState(coupons, "AVAILABLE", now).map((c) => c.id)).toEqual(["a", "b"]);
  });

  it("returns used and expired coupons under their own chips", () => {
    expect(filterByState(coupons, "USED", now).map((c) => c.id)).toEqual(["c"]);
    expect(filterByState(coupons, "EXPIRED", now).map((c) => c.id)).toEqual(["d"]);
  });
});

describe("claimErrorKey", () => {
  it("maps known claim errors to their copy", () => {
    expect(claimErrorKey("COUPON_INVALID")).toBe("promo.errors.COUPON_INVALID");
    expect(claimErrorKey("COUPON_NOT_APPLICABLE")).toBe("promo.errors.COUPON_NOT_APPLICABLE");
  });

  it("falls back to the generic message for anything else", () => {
    expect(claimErrorKey("NETWORK")).toBe("promo.errors.GENERIC");
    expect(claimErrorKey(undefined)).toBe("promo.errors.GENERIC");
  });
});
