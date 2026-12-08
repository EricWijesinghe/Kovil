import { describe, expect, it } from "vitest";
import { isOnSale, toggledCount } from "./likeMath";

describe("toggledCount", () => {
  it("adds one on like and removes one on unlike", () => {
    expect(toggledCount(4, true)).toBe(5);
    expect(toggledCount(4, false)).toBe(3);
  });

  it("never goes below zero", () => {
    expect(toggledCount(0, false)).toBe(0);
  });
});

describe("isOnSale", () => {
  it("is true only for a live product priced below its compare-at price", () => {
    expect(isOnSale({ status: "LIVE", priceKrw: 40_000, compareAtKrw: 50_000 })).toBe(true);
    expect(isOnSale({ status: "LIVE", priceKrw: 50_000, compareAtKrw: null })).toBe(false);
    expect(isOnSale({ status: "LIVE", priceKrw: 50_000, compareAtKrw: 50_000 })).toBe(false);
    expect(isOnSale({ status: "SOLD_OUT", priceKrw: 40_000, compareAtKrw: 50_000 })).toBe(false);
  });
});
