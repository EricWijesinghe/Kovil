import { describe, expect, it } from "vitest";
<<<<<<< HEAD
import { addBusinessDays, businessDaysBetween, canCancel, canStartClaim, DISPATCH_BUSINESS_DAYS, isSoldOut, paidPhase, priceRows, shipmentLabel } from "./status";
=======
import { addBusinessDays, businessDaysBetween, cancelMode, cancelRequestPending, canStartClaim, DISPATCH_BUSINESS_DAYS, isSoldOut, paidPhase, shipmentLabel } from "./status";
>>>>>>> origin/main
import type { Order, Shipment } from "../api/commerceTypes";

const order = (status: Order["status"], sellerStatus: Order["sellers"][number]["status"]): Pick<Order, "status" | "sellers"> => ({
  status,
  sellers: [{ sellerId: "s", status: sellerStatus, items: [], shipment: null }],
});

describe("cancelMode", () => {
  it("is instant before the seller confirms", () => {
    expect(cancelMode(order("PAID", "PAID"))).toBe("instant");
  });
  it("becomes a request once the seller is preparing", () => {
    expect(cancelMode(order("PAID", "PREPARING"))).toBe("request");
  });
  it("is closed after shipment or when not paid", () => {
    expect(cancelMode(order("PAID", "SHIPPED"))).toBeNull();
    expect(cancelMode(order("PAID", "DELIVERED"))).toBeNull();
    expect(cancelMode(order("CREATED", "PENDING"))).toBeNull();
    expect(cancelMode(order("CANCELLED", "CANCELLED"))).toBeNull();
  });
});

describe("cancelRequestPending", () => {
  it("is true only while the seller has not responded", () => {
    const base = order("PAID", "PREPARING");
    expect(cancelRequestPending({ ...base, cancelRequest: { status: "PENDING", requestedAt: "2026-01-01T00:00:00Z" } })).toBe(true);
    expect(cancelRequestPending({ ...base, cancelRequest: { status: "REJECTED", requestedAt: "2026-01-01T00:00:00Z" } })).toBe(false);
    expect(cancelRequestPending({ ...base, cancelRequest: null })).toBe(false);
  });
});

describe("paidPhase", () => {
  it("splits paid orders into awaiting-confirm and preparing", () => {
    expect(paidPhase(order("PAID", "PAID"))).toBe("paid");
    expect(paidPhase(order("PAID", "PREPARING"))).toBe("preparing");
    expect(paidPhase(order("PAID", "SHIPPED"))).toBeNull();
    expect(paidPhase(order("CREATED", "PENDING"))).toBeNull();
  });
});

describe("shipmentLabel", () => {
  it("falls back to not-shipped when no shipment", () => {
    expect(shipmentLabel(null, (k) => k)).toBe("order.notShipped");
  });
  it("passes carrier and tracking as args", () => {
    const s: Shipment = { carrierCode: "cj", trackingNo: "1234-5678", shippedAt: "2026-01-01T00:00:00Z" };
    expect(shipmentLabel(s, (k, a) => `${k}:${a?.carrier}:${a?.trackingNo}`)).toBe("order.tracking:cj:1234-5678");
  });
});

describe("canStartClaim", () => {
  it("opens the problem entry on paid orders and on delivered seller splits", () => {
    expect(canStartClaim(order("PAID", "PAID"))).toBe(true);
    expect(canStartClaim(order("PARTIAL", "DELIVERED"))).toBe(true);
    expect(canStartClaim(order("PARTIAL", "SHIPPED"))).toBe(false);
    expect(canStartClaim(order("CANCELLED", "PAID"))).toBe(false);
  });
});

describe("isSoldOut", () => {
  it("matches only a cancelled order with the seller sold-out reason", () => {
    expect(isSoldOut({ status: "CANCELLED", cancelReason: "SELLER_SOLD_OUT" })).toBe(true);
    expect(isSoldOut({ status: "CANCELLED", cancelReason: "BUYER_CANCELLED" })).toBe(false);
    expect(isSoldOut({ status: "PAID", cancelReason: null })).toBe(false);
  });
});

describe("businessDaysBetween", () => {
  it("skips weekends and counts up to the end date", () => {
    // Tue Dec 8 2026 to Tue Dec 15 2026: Wed, Thu, Fri, Mon, Tue
    expect(businessDaysBetween(new Date("2026-12-08T14:51:00Z"), new Date("2026-12-15T09:00:00Z"))).toBe(5);
  });

  it("is zero for the same day and for a backwards range", () => {
    expect(businessDaysBetween(new Date("2026-12-08T00:00:00Z"), new Date("2026-12-08T23:00:00Z"))).toBe(0);
    expect(businessDaysBetween(new Date("2026-12-10T00:00:00Z"), new Date("2026-12-08T00:00:00Z"))).toBe(0);
  });
});

describe("priceRows", () => {
  const base = { itemsKrw: 50_000, shippingKrw: 3_000, discountKrw: 0, pointsKrw: 0 };

  it("shows only items and shipping when no coupon or points were used", () => {
    expect(priceRows(base)).toEqual([
      { key: "items", krw: 50_000 },
      { key: "shipping", krw: 3_000 },
    ]);
  });

  it("subtracts coupon and points as negative rows, in fixed order", () => {
    expect(priceRows({ ...base, discountKrw: 5_000, pointsKrw: 1_000 })).toEqual([
      { key: "items", krw: 50_000 },
      { key: "shipping", krw: 3_000 },
      { key: "coupon", krw: -5_000 },
      { key: "points", krw: -1_000 },
    ]);
  });
});

describe("addBusinessDays", () => {
  it("skips the weekend when counting the dispatch deadline", () => {
    // 2026-12-09 is a Wednesday; +2 business days is Friday 2026-12-11.
    expect(addBusinessDays(new Date("2026-12-09T10:00:00Z"), DISPATCH_BUSINESS_DAYS).toISOString().slice(0, 10)).toBe("2026-12-11");
    // Friday +2 lands on Tuesday.
    expect(addBusinessDays(new Date("2026-12-11T10:00:00Z"), 2).toISOString().slice(0, 10)).toBe("2026-12-15");
  });
});
