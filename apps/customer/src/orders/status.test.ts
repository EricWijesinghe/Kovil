import { describe, expect, it } from "vitest";
import { canCancel, canStartClaim, paidPhase, shipmentLabel } from "./status";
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
