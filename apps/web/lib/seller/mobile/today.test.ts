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
      0,
    );
    expect(counts.newOrders).toBe(2);
    expect(counts.trackingMissing).toBe(1);
    expect(counts.claims).toBe(3);
  });

  it("passes the pending buyer cancel-request count through", () => {
    expect(countToday([order("f", "PREPARING")], 0, 2).cancelRequests).toBe(2);
  });

  it("returns zero counts for an empty seller and leaves unwired cards null, not zero", () => {
    expect(countToday([], 0, 0)).toEqual({
      newOrders: 0,
      trackingMissing: 0,
      claims: 0,
      shipDeadline: null,
      chats: null,
      cancelRequests: 0,
    });
  });
});
