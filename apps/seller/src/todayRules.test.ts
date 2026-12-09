import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { statusKey, summarizeToday } from "./todayRules";

const order = (status: string): SellerOrder => ({ id: status, status, subtotalKrw: 0, items: [] });

describe("summarizeToday", () => {
  it("counts paid orders as new and paid or preparing as ship-due", () => {
    const orders = [order("PAID"), order("PREPARING"), order("SHIPPED"), order("PAID")];

    expect(summarizeToday(orders)).toEqual({ newOrders: 2, shipDue: 3 });
  });

  it("returns zeros for an empty feed", () => {
    expect(summarizeToday([])).toEqual({ newOrders: 0, shipDue: 0 });
  });
});

describe("statusKey", () => {
  it("passes known statuses through and hides unknown enum names", () => {
    expect(statusKey("SHIPPED")).toBe("SHIPPED");
    expect(statusKey("SOMETHING_NEW")).toBe("UNKNOWN");
  });
});
