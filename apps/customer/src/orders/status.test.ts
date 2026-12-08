import { describe, expect, it } from "vitest";
import { cancelMode, cancelRequestPending, paidPhase, shipmentLabel } from "./status";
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
