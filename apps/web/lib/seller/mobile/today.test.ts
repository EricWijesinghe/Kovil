import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { countChatsAwaitingReply, countToday, deadlineOrders, isDueSoon } from "./today";

const NOW = Date.parse("2026-12-09T09:00:00Z");
const HOUR = 60 * 60 * 1000;

const order = (
  id: string,
  status: SellerOrder["status"],
  options: { shipped?: boolean; deadline?: string | null } = {},
): SellerOrder => ({
  id,
  orderNo: `KV-${id}`,
  status,
  subtotalKrw: 1000,
  items: [],
  shipment: options.shipped ? { carrierCode: "CJ", trackingNo: "1", shippedAt: "2026-12-08T00:00:00Z" } : null,
  paidAt: "2026-12-07T09:00:00Z",
  shipDeadlineAt: options.deadline === undefined ? "2026-12-09T20:00:00Z" : options.deadline,
});

const none = { claims: 0, chats: 0, deletedProducts: 0, cancelRequests: 0 };

describe("countToday", () => {
  it("counts paid orders as new and preparing orders without a tracking number as missing", () => {
    const counts = countToday(
      [order("a", "PAID"), order("b", "PAID"), order("c", "PREPARING"), order("d", "PREPARING", { shipped: true }), order("e", "SHIPPED")],
      { ...none, claims: 3 },
      NOW,
    );
    expect(counts.newOrders).toBe(2);
    expect(counts.trackingMissing).toBe(1);
    expect(counts.claims).toBe(3);
  });

  it("counts unshipped groups due within 24 hours, including overdue ones", () => {
    const counts = countToday(
      [
        order("a", "PAID", { deadline: new Date(NOW + 23 * HOUR).toISOString() }),
        order("b", "PREPARING", { deadline: new Date(NOW - HOUR).toISOString() }),
        order("c", "PAID", { deadline: new Date(NOW + 30 * HOUR).toISOString() }),
        order("d", "PREPARING", { shipped: true, deadline: new Date(NOW + HOUR).toISOString() }),
      ],
      none,
      NOW,
    );
    expect(counts.shipDeadline).toBe(2);
  });

  it("passes chats, deleted products and claims through and cancel requests", () => {
    expect(countToday([], { claims: 4, chats: 2, deletedProducts: 1, cancelRequests: 3 }, NOW)).toEqual({
      newOrders: 0,
      shipDeadline: 0,
      trackingMissing: 0,
      chats: 2,
      claims: 4,
      cancelRequests: 3,
      deletedProducts: 1,
    });
  });
});

describe("isDueSoon", () => {
  it("is false for an order without a deadline", () => {
    expect(isDueSoon(order("a", "PAID", { deadline: null }), NOW)).toBe(false);
  });
});

describe("deadlineOrders", () => {
  it("lists unshipped orders soonest deadline first, up to the limit", () => {
    const list = deadlineOrders(
      [
        order("late", "PAID", { deadline: "2026-12-11T00:00:00Z" }),
        order("soon", "PREPARING", { deadline: "2026-12-09T12:00:00Z" }),
        order("shipped", "PREPARING", { shipped: true, deadline: "2026-12-09T10:00:00Z" }),
        order("mid", "PAID", { deadline: "2026-12-10T00:00:00Z" }),
      ],
      2,
    );
    expect(list.map((o) => o.id)).toEqual(["soon", "mid"]);
  });
});

describe("countChatsAwaitingReply", () => {
  it("counts threads with unread messages", () => {
    expect(
      countChatsAwaitingReply([
        { id: "t1", unreadCount: 2 },
        { id: "t2", unreadCount: 0 },
        { id: "t3", unreadCount: 1 },
      ]),
    ).toBe(2);
  });
});
