import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";
import type { SellerCoupon } from "../../api/sellerCoupons";
import { buildCreateRequest, displayStatus, parseKrw, stopModalCopy, type CouponFormInput } from "./logic";

const enCopy = JSON.parse(
  readFileSync(new URL("../../../../../packages/i18n/locales/pending/p2-seller-coupons.en.json", import.meta.url), "utf8"),
) as { sellerCoupons: { stop: { body: string; title: string } } };

const base: CouponFormInput = {
  name: "Winter sale",
  kind: "FIXED",
  amount: "3000",
  percent: "",
  maxDiscount: "",
  minSpend: "20000",
  startsOn: "2026-12-10",
  endsOn: "2026-12-20",
  quantity: "100",
  issuance: "CODE",
};

describe("buildCreateRequest", () => {
  it("builds a fixed-amount body with the period end on the last day", () => {
    const r = buildCreateRequest(base);
    expect(r.ok).toBe(true);
    if (!r.ok) return;
    expect(r.body).toMatchObject({ kind: "FIXED", valueKrw: 3000, percent: null, capKrw: null, minSpendKrw: 20000, totalQuota: 100 });
    expect(r.body.endsAt).toBe("2026-12-20T23:59:59.999Z");
  });

  it("requires a maximum discount amount for percentage coupons", () => {
    expect(buildCreateRequest({ ...base, kind: "PERCENT", amount: "", percent: "10", maxDiscount: "" })).toEqual({
      ok: false,
      error: "maxDiscount",
    });
    const ok = buildCreateRequest({ ...base, kind: "PERCENT", amount: "", percent: "10", maxDiscount: "5000" });
    expect(ok.ok && ok.body).toMatchObject({ kind: "PERCENT", percent: 10, capKrw: 5000, valueKrw: null });
  });

  it("rejects percentages outside 1..100 and an end before the start", () => {
    expect(buildCreateRequest({ ...base, kind: "PERCENT", percent: "101", maxDiscount: "1000" })).toMatchObject({ error: "percent" });
    expect(buildCreateRequest({ ...base, startsOn: "2026-12-20", endsOn: "2026-12-10" })).toMatchObject({ error: "period" });
  });
});

describe("parseKrw", () => {
  it("accepts whole won with separators and rejects decimals", () => {
    expect(parseKrw("1,200")).toBe(1200);
    expect(parseKrw("")).toBe(0);
    expect(Number.isNaN(parseKrw("12.5"))).toBe(true);
  });
});

describe("displayStatus", () => {
  const coupon = { status: "ACTIVE", endsAt: "2026-12-20T23:59:59.999Z" } as SellerCoupon;

  it("shows an active coupon past its end as ended and a stopped one as stopped", () => {
    expect(displayStatus(coupon, new Date("2026-12-21T00:00:00Z"))).toBe("ENDED");
    expect(displayStatus({ ...coupon, status: "STOPPED" }, new Date("2026-12-11T00:00:00Z"))).toBe("STOPPED");
  });
});

describe("stop modal copy", () => {
  it("states that only new issuance stops, matching the seller spec (S2-11)", () => {
    expect(enCopy.sellerCoupons.stop.body).toBe("Stops new issuance only. Coupons already received can be used until their expiry.");
    expect(stopModalCopy().bodyKey).toBe("sellerCoupons.stop.body");
  });
});
