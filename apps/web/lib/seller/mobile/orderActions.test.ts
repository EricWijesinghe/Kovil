import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { canMarkSoldOut } from "./orderActions";

const order = (over: Partial<SellerOrder>): SellerOrder => ({
  id: "o1",
  status: "PAID",
  subtotalKrw: 1000,
  items: [],
  shipment: null,
  orderNo: "KV-1",
  paidAt: null,
  shipDeadlineAt: null,
  ...over,
});

describe("web seller order actions", () => {
  it("sold-out is open before shipment only", () => {
    expect(canMarkSoldOut(order({ status: "PAID" }))).toBe(true);
    expect(canMarkSoldOut(order({ status: "SHIPPED" }))).toBe(false);
  });
});
