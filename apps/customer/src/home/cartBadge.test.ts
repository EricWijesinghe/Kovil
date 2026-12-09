import { describe, expect, it } from "vitest";
import { cartBadgeLabel } from "./cartBadge";

describe("cartBadgeLabel", () => {
  it("hides the badge for an empty cart", () => {
    expect(cartBadgeLabel(0)).toBeNull();
  });

  it("shows the count and caps it at 99+", () => {
    expect(cartBadgeLabel(3)).toBe("3");
    expect(cartBadgeLabel(120)).toBe("99+");
  });
});
