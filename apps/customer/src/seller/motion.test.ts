import { describe, expect, it } from "vitest";
import { actionBarPaddingBottom, sellerFadeMs } from "./motion";

describe("sellerFadeMs", () => {
  it("fades over the base duration when motion is allowed", () => {
    expect(sellerFadeMs(false)).toBe(260);
  });
  it("collapses to an instant change under reduced motion", () => {
    expect(sellerFadeMs(true)).toBe(0);
  });
});

describe("actionBarPaddingBottom", () => {
  it("adds the safe-area inset to the bar padding", () => {
    expect(actionBarPaddingBottom(12, 34)).toBe(46);
  });
  it("keeps the padding when there is no inset", () => {
    expect(actionBarPaddingBottom(12, 0)).toBe(12);
  });
  it("rejects negative or NaN input", () => {
    expect(() => actionBarPaddingBottom(-1, 0)).toThrow(RangeError);
    expect(() => actionBarPaddingBottom(12, Number.NaN)).toThrow(RangeError);
  });
});
