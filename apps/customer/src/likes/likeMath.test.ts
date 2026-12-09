import { describe, expect, it } from "vitest";
import { toWishTile, isOnSale, toggledCount } from "./likeMath";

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

describe("toWishTile", () => {
  const base = {
    productId: "p-1",
    title: "Half coat",
    priceKrw: 40000,
    status: "LIVE",
    likeCount: 3,
    likedAt: "2026-12-01T00:00:00Z",
    compareAtKrw: 50000,
    thumbnailUrl: "https://img.example.com/coat.jpg",
    soldOut: false,
  };

  it("maps the liked row onto a tile with its photo and sale prices", () => {
    expect(toWishTile(base)).toEqual({
      id: "p-1",
      title: "Half coat",
      brand: "",
      priceKrw: 40000,
      compareAtKrw: 50000,
      thumbnailUrl: "https://img.example.com/coat.jpg",
      soldOut: false,
    });
  });

  it("greys out sold-out and removed products", () => {
    expect(toWishTile({ ...base, soldOut: true }).soldOut).toBe(true);
    expect(toWishTile({ ...base, status: "HIDDEN" }).soldOut).toBe(true);
  });

  it("leaves the photo empty when the product has none", () => {
    expect(toWishTile({ ...base, thumbnailUrl: null, compareAtKrw: null })).toMatchObject({
      thumbnailUrl: "",
      compareAtKrw: undefined,
    });
  });
});
