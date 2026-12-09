import { describe, expect, it } from "vitest";
import type { OrderSummary } from "../api/commerceTypes";
import { inProgressOrders, OPEN_ORDER_STATUSES } from "./withdrawal";

const order = (id: string, status: string): OrderSummary =>
  ({ id, orderNo: `2026-${id}`, status, totalKrw: 10000, createdAt: "2026-12-01T00:00:00Z" }) as OrderSummary;

describe("inProgressOrders", () => {
  it("keeps only orders that still block deletion", () => {
    const items = [order("1", "PAID"), order("2", "PURCHASE_CONFIRMED"), order("3", "DELIVERED"), order("4", "CANCELLED")];

    expect(inProgressOrders(items).map((o) => o.id)).toEqual(["1", "3"]);
  });

  it("matches the server's blocking statuses", () => {
    expect([...OPEN_ORDER_STATUSES]).toEqual(["PAID", "PREPARING", "SHIPPED", "DELIVERED"]);
  });
});
