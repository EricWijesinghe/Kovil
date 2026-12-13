import { describe, expect, it } from "vitest";
import { ORDER_FILTERS, orderFilterParam } from "./orderFilters";

describe("orderFilterParam", () => {
  it("sends no status for ALL", () => {
    expect(orderFilterParam("ALL")).toBeUndefined();
  });

  it("sends the chip name for every other filter", () => {
    for (const filter of ORDER_FILTERS.filter((f) => f !== "ALL")) {
      expect(orderFilterParam(filter)).toBe(filter);
    }
  });

  it("offers the six prototype chips in order", () => {
    expect(ORDER_FILTERS).toEqual(["ALL", "PAID", "PREPARING", "SHIPPED", "DELIVERED", "CANCELLED"]);
  });
});
