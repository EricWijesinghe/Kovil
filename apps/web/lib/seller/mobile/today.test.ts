import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { countToday } from "./today";

const order = (id: string, status: SellerOrder["status"], shipped = false): SellerOrder => ({
  id,
  status,
  subtotalKrw: 1000,
  items: [],
  shipment: shipped ? { carrierCode: "CJ", trackingNo: "1", shippedAt: "2026-12-08T00:00:00Z" } : null,
});

describe("countToday", () => {
  it("counts paid orders as new and preparing orders without a tracking number as missing", () => {
    const counts = countToday(
      [order("a", "PAID"), order("b", "PAID"), order("c", "PREPARING"), order("d", "PREPARING", true), order("e", "SHIPPED")],
      3,
    );
    expect(counts.newOrders).toBe(2);
    expect(counts.trackingMissing).toBe(1);
    expect(counts.claims).toBe(3);
  });

  it("counts pending buyer cancel requests from the order list", () => {
    const pending = { ...order("f", "PREPARING"), cancelRequest: "PENDING" as const };
    expect(countToday([pending, order("g", "PREPARING")], 0).cancelRequests).toBe(1);
  });

  it("returns zero counts for an empty seller and leaves unwired cards null, not zero", () => {
    expect(countToday([], 0)).toEqual({
      newOrders: 0,
      trackingMissing: 0,
      claims: 0,
      shipDeadline: null,
      chats: null,
      cancelRequests: 0,
    });
  });
});
