import { describe, expect, it } from "vitest";
import { clampIndex, rubberBand, snapIndex } from "./tab-drag";

describe("tab drag maths", () => {
  it("clamps indices to the tab range", () => {
    expect(clampIndex(-1, 4)).toBe(0);
    expect(clampIndex(9, 4)).toBe(3);
    expect(clampIndex(2, 0)).toBe(0);
  });

  it("rubber-bands past an end: positive, growing, below the dimension", () => {
    expect(rubberBand(0, 300)).toBe(0);
    const small = rubberBand(20, 300);
    const large = rubberBand(200, 300);
    expect(small).toBeGreaterThan(0);
    expect(large).toBeGreaterThan(small);
    expect(large).toBeLessThan(300);
  });

  it("snaps by position, and by fling velocity projected forward", () => {
    expect(snapIndex(100, 0, 100, 0.18, 4)).toBe(1);
    expect(snapIndex(140, 0, 100, 0.18, 4)).toBe(1);
    // A fast fling to the right carries the capsule past the next tab.
    expect(snapIndex(140, 1000, 100, 0.18, 4)).toBe(3);
    expect(snapIndex(-50, -2000, 100, 0.18, 4)).toBe(0);
    expect(snapIndex(50, 0, 0, 0.18, 4)).toBe(0);
  });
});
