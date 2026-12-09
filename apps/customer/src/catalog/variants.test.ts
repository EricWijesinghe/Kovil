import { describe, expect, it } from "vitest";
import type { Product } from "../api/types";
import { firstInStock, isSizeSoldOut, optionChip, sizesOf } from "./variants";

const product = {
  sizeChart: [{ size: "S" }, { size: "M" }, { size: "L" }],
  variants: [
    { id: "M-black", size: "M", color: "Black", stock: 0 },
    { id: "L-black", size: "L", color: "Black", stock: 2 },
    { id: "S-oat", size: "S", color: "Oat", stock: 1 },
  ],
} as unknown as Product;

describe("variant helpers", () => {
  it("orders sizes by the size chart", () => {
    expect(sizesOf(product)).toEqual(["S", "M", "L"]);
  });

  it("marks a size sold out only when every colour is empty", () => {
    expect(isSizeSoldOut(product, "M")).toBe(true);
    expect(isSizeSoldOut(product, "L")).toBe(false);
  });

  it("picks the first in-stock variant for a size", () => {
    expect(firstInStock(product, "M")).toBeUndefined();
    expect(firstInStock(product, "L")?.id).toBe("L-black");
  });

  it("strikes and disables a sold-out option chip", () => {
    expect(optionChip("M", true, "Sold out")).toEqual({ label: "M · Sold out", strike: true, selectable: false });
  });

  it("leaves an in-stock option chip plain and selectable", () => {
    expect(optionChip("L", false, "Sold out")).toEqual({ label: "L", strike: false, selectable: true });
  });
});
