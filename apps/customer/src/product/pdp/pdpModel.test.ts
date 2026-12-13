import { describe, expect, it } from "vitest";
import { ApiError } from "../../api/client";
import { clampQty, isGone, optionTotal, reviewPointsAt, shipsBy, sizeTable, tabsFor, toInch } from "./pdpModel";

describe("pdp model", () => {
  it("swaps Size for Ingredients on cosmetics", () => {
    expect(tabsFor(false)).toEqual(["details", "size", "reviews", "ootd", "qna"]);
    expect(tabsFor(true)).toEqual(["details", "ingredients", "reviews", "ootd", "qna"]);
  });

  it("treats 404 and 410 as a removed item, anything else as a load failure", () => {
    expect(isGone(new ApiError(404, "NOT_FOUND"))).toBe(true);
    expect(isGone(new ApiError(410, "GONE"))).toBe(true);
    expect(isGone(new ApiError(503, "DOWN"))).toBe(false);
    expect(isGone(new TypeError("Network request failed"))).toBe(false);
  });

  it("builds the size table with the buyer's system, KR and the measured columns", () => {
    const table = sizeTable(
      [{ size: "55", chestCm: 52, lengthCm: 76 }, { size: "66", chestCm: 55 }],
      [{ size: "55", us: "4–6", eu: "36", uk: "8", jp: "9" }],
      "US",
    );
    expect(table.measures).toEqual(["chestCm", "lengthCm"]);
    expect(table.rows).toEqual([
      { converted: "4–6", kr: "55", cells: [52, 76] },
      { converted: "–", kr: "66", cells: [55, undefined] },
    ]);
    expect(toInch(52)).toBe("20.5");
  });

  it("totals the option sheet with the coupon and clamps quantity to stock", () => {
    expect(optionTotal(99_900, 1, 19_980)).toEqual({ subtotal: 99_900, discount: 19_980, total: 79_920 });
    expect(optionTotal(10_000, 2, 50_000).total).toBe(0);
    expect(clampQty(0, 5)).toBe(1);
    expect(clampQty(9, 3)).toBe(3);
  });

  it("states review points at the price and the ships-by date", () => {
    expect(reviewPointsAt(79_920)).toBe(1_000);
    expect(reviewPointsAt(12_000)).toBe(600);
    expect(shipsBy(new Date(2026, 11, 8), 2).getDate()).toBe(10);
  });
});
