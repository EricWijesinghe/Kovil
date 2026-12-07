import { describe, expect, it } from "vitest";
import { releaseIndex } from "./LiquidSegmented";

describe("releaseIndex", () => {
  it("returns 0 for an unmeasured or empty track", () => {
    expect(releaseIndex(50, 0, 0, 3)).toBe(0);
    expect(releaseIndex(50, 0, 100, 0)).toBe(0);
  });

  it("snaps to the nearest segment without velocity", () => {
    expect(releaseIndex(40, 0, 100, 4)).toBe(0);
    expect(releaseIndex(60, 0, 100, 4)).toBe(1);
    expect(releaseIndex(260, 0, 100, 4)).toBe(3);
  });

  it("projects a fling forward and clamps to the ends", () => {
    // 0.2 px/ms over the 180 ms projection adds 36 px: 80 + 36 = 116, next segment.
    expect(releaseIndex(80, 0.2, 100, 4)).toBe(1);
    expect(releaseIndex(80, 5, 100, 4)).toBe(3);
    expect(releaseIndex(-300, -5, 100, 4)).toBe(0);
  });
});
