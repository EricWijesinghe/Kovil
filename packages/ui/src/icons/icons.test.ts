import { describe, expect, it } from "vitest";
import { ICON_NAMES, ICON_PATHS } from "./paths";
import { blobEdges, burstDroplets, clamp01, fillLevel, motionProgress, rippleRing, wobbleDegrees } from "./motion-math";

describe("icon geometry", () => {
  it("has a unique name and non-empty path set for every icon", () => {
    expect(new Set(ICON_NAMES).size).toBe(ICON_NAMES.length);
    for (const name of ICON_NAMES) {
      expect(ICON_PATHS[name].d.length, name).toBeGreaterThan(0);
      for (const d of ICON_PATHS[name].d) expect(d, name).toMatch(/^M/);
    }
  });
});

describe("motion math", () => {
  it("collapses every curve to its end state under reduced motion", () => {
    expect(motionProgress(true, 0)).toBe(0);
    expect(motionProgress(true, 0.4)).toBe(1);
    expect(motionProgress(false, 0.4)).toBe(0.4);
  });

  it("clamps progress and fills monotonically", () => {
    expect(clamp01(-1)).toBe(0);
    expect(clamp01(2)).toBe(1);
    expect(fillLevel(0)).toBe(0);
    expect(fillLevel(1)).toBe(1);
    expect(fillLevel(0.5)).toBeGreaterThan(fillLevel(0.25));
  });

  it("spreads droplets evenly and fades them out", () => {
    const start = burstDroplets(6, 20, 0);
    expect(start.every((d) => d.x === 0 && d.y === 0)).toBe(true);
    const end = burstDroplets(6, 20, 1);
    for (const d of end) expect(Math.hypot(d.x, d.y)).toBeCloseTo(20, 6);
    expect(end.every((d) => d.opacity === 0)).toBe(true);
  });

  it("expands the ripple and fades it", () => {
    expect(rippleRing(0, 40)).toEqual({ radius: 0, opacity: 0.35 });
    expect(rippleRing(1, 40)).toEqual({ radius: 40, opacity: 0 });
  });

  it("damps the wobble to zero at both ends", () => {
    expect(wobbleDegrees(0)).toBe(0);
    expect(wobbleDegrees(1)).toBe(0);
    expect(Math.abs(wobbleDegrees(0.2))).toBeGreaterThan(0);
  });

  it("stretches the tab blob toward the leading edge", () => {
    const rest = blobEdges(50, 150, 20, 0);
    expect(rest).toEqual({ left: 30, right: 70 });
    const end = blobEdges(50, 150, 20, 1);
    expect(end).toEqual({ left: 130, right: 170 });
    const mid = blobEdges(50, 150, 20, 0.5);
    // Leading (right) edge is ahead of the trailing (left) edge mid-travel.
    expect(mid.right - 70).toBeGreaterThan(mid.left - 30);
    expect(blobEdges(50, 150, 20, 0.5, 0.5).right).toBeGreaterThan(mid.right);
  });
});
