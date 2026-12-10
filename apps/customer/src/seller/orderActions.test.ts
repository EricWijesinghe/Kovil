import { describe, expect, it } from "vitest";
import type { SellerOrder } from "../api/commerceTypes";
import { DEFAULT_SOLD_OUT_REASON, SOLD_OUT_REASONS, canMarkSoldOut } from "./orderActions";

const order = (over: Partial<SellerOrder>): SellerOrder =>
  ({ id: "o1", status: "PAID", subtotalKrw: 1000, items: [], shipment: null, ...over }) as SellerOrder;

describe("sold-out cancel", () => {
  it("offers the four picker reasons with OUT_OF_STOCK as default", () => {
    expect(SOLD_OUT_REASONS).toEqual(["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"]);
    expect(DEFAULT_SOLD_OUT_REASON).toBe("OUT_OF_STOCK");
  });

  it("is open only before shipment", () => {
    expect(canMarkSoldOut(order({ status: "PAID" }))).toBe(true);
    expect(canMarkSoldOut(order({ status: "PREPARING" }))).toBe(true);
    expect(canMarkSoldOut(order({ status: "SHIPPED" }))).toBe(false);
  });
});
