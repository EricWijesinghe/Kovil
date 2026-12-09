import { describe, expect, it } from "vitest";
import type { Product } from "../api/types";
import { firstInStock, isSizeSoldOut, sizeLabelOf, sizesOf } from "./variants";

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

  it("labels a size with its US conversion and keeps the Korean size small", () => {
    const top = { variants: [{ size: "66", usSize: "8" }, { size: "77", usSize: null }] } as unknown as Product;
    expect(sizeLabelOf(top, "66")).toEqual({ label: "8", kr: "66" });
    expect(sizeLabelOf(top, "77")).toEqual({ label: "77", kr: null });
  });
});
