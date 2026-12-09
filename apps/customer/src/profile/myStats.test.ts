import { describe, expect, it } from "vitest";
import { wishlistCountLabel } from "./myStats";

describe("wishlistCountLabel", () => {
  it("shows the exact count when the list is complete", () => {
    expect(wishlistCountLabel({ items: [1, 2, 3], nextCursor: null })).toBe("3");
  });

  it("marks a partial first page with a plus", () => {
    expect(wishlistCountLabel({ items: [1, 2], nextCursor: "c2" })).toBe("2+");
  });

  it("shows zero for an empty wishlist", () => {
    expect(wishlistCountLabel({ items: [], nextCursor: null })).toBe("0");
  });
});
