import { describe, expect, it } from "vitest";
import { autoConfirmDate, businessDaysBetween, canCancel, canStartClaim, isSoldOut, paidPhase, refundHelpState, shipmentLabel } from "./status";
import type { Order, Shipment } from "../api/commerceTypes";

const order = (status: Order["status"], sellerStatus: Order["sellers"][number]["status"]): Pick<Order, "status" | "sellers"> => ({
  status,
  sellers: [{ sellerId: "s", status: sellerStatus, items: [], shipment: null }],
});

describe("canCancel", () => {
  it("allows cancel only when paid and not yet shipped", () => {
    expect(canCancel(order("PAID", "PAID"))).toBe(true);
    expect(canCancel(order("PAID", "PREPARING"))).toBe(true);
    expect(canCancel(order("PAID", "SHIPPED"))).toBe(false);
    expect(canCancel(order("CREATED", "PENDING"))).toBe(false);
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

describe("autoConfirmDate", () => {
  it("is seven days after delivery and null before delivery", () => {
    expect(autoConfirmDate("2026-12-01T00:00:00Z")?.toISOString()).toBe("2026-12-08T00:00:00.000Z");
    expect(autoConfirmDate(null)).toBeNull();
    expect(autoConfirmDate(undefined)).toBeNull();
  });
});

describe("refundHelpState", () => {
  const now = new Date("2026-12-14T00:00:00Z"); // Monday
  it("counts business days from the cancel time, not order creation", () => {
    const state = refundHelpState({ createdAt: "2026-11-01T00:00:00Z", cancelledAt: "2026-12-07T00:00:00Z" }, now);
    expect(state).toEqual({ days: 5, helpOpen: false });
  });
  it("opens help after ten business days from cancellation", () => {
    const state = refundHelpState({ createdAt: "2026-12-01T00:00:00Z", cancelledAt: "2026-11-30T00:00:00Z" }, now);
    expect(state.helpOpen).toBe(true);
  });
  it("falls back to creation time when no cancel time is known", () => {
    expect(refundHelpState({ createdAt: "2026-12-07T00:00:00Z", cancelledAt: null }, now).days).toBe(5);
  });
});
