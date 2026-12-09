import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { countToday } from "./today";

const NOW = new Date("2026-12-08T09:00:00Z");

const order = (
  id: string,
  status: SellerOrder["status"],
  opts: { shipped?: boolean; dueAt?: string | null } = {},
): SellerOrder => ({
  id,
  status,
  subtotalKrw: 1000,
  items: [],
  shipment: opts.shipped ? { carrierCode: "CJ", trackingNo: "1", shippedAt: "2026-12-08T00:00:00Z" } : null,
  dueAt: opts.dueAt === undefined ? null : opts.dueAt,
});

describe("countToday", () => {
  it("counts paid orders as new and preparing orders without a tracking number as missing", () => {
    const counts = countToday(
      [order("a", "PAID"), order("b", "PAID"), order("c", "PREPARING"), order("d", "PREPARING", { shipped: true }), order("e", "SHIPPED")],
      3,
      NOW,
    );
    expect(counts.newOrders).toBe(2);
    expect(counts.trackingMissing).toBe(1);
    expect(counts.claims).toBe(3);
  });

  it("counts unshipped orders due within 24 hours as shipping deadline soon", () => {
    const counts = countToday(
      [
        order("soon", "PREPARING", { dueAt: "2026-12-08T18:00:00Z" }),
        order("later", "PAID", { dueAt: "2026-12-12T00:00:00Z" }),
        order("shipped", "PREPARING", { shipped: true, dueAt: "2026-12-08T18:00:00Z" }),
        order("unpaid", "PENDING_PAYMENT", { dueAt: "2026-12-08T18:00:00Z" }),
      ],
      0,
      NOW,
    );
    expect(counts.shipDeadline).toBe(1);
  });

  it("returns zero counts for an empty seller and leaves unwired cards null, not zero", () => {
    expect(countToday([], 0, NOW)).toEqual({
      newOrders: 0,
      shipDeadline: 0,
      trackingMissing: 0,
      claims: 0,
      chats: null,
      cancelRequests: null,
    });
  });
});
