import { describe, expect, it } from "vitest";
import {
  ADD_BUMP_SCALE, addBumpScale, AQUA_PERIOD_S, aquaDrift, aquaPeriodS, jellyScale, liquidLevel, rippleMaxRadius, rippleRadius, shimmerOffset,
  DISMISS_FRACTION, DURATION, HIGHLIGHT_OPACITY, LARGE_TITLE_DISTANCE, PRESS_SCALE, SPRING, SPRING_PRESETS,
  highlightOpacity, largeTitleProgress, largeTitleSize, shouldDismissSheet, sheetDragOffset, stackAnimation, staggerDelay, transitionFor,
} from "./motion";

describe("spring presets", () => {
  it("keeps the legacy SPRING export equal to the smooth preset", () => {
    expect(SPRING).toEqual(SPRING_PRESETS.smooth);
  });

  it("orders damping so bouncy is the least damped and snappy the most", () => {
    expect(SPRING_PRESETS.bouncy.damping).toBeLessThan(SPRING_PRESETS.smooth.damping);
    expect(SPRING_PRESETS.smooth.damping).toBeLessThan(SPRING_PRESETS.snappy.damping);
  });

  it("keeps non-bouncy presets near critical damping (ratio 0.8-0.95)", () => {
    for (const p of [SPRING_PRESETS.snappy, SPRING_PRESETS.smooth, SPRING_PRESETS.gentle]) {
      const ratio = p.damping / (2 * Math.sqrt(p.stiffness * p.mass));
      expect(ratio).toBeGreaterThanOrEqual(0.8);
      expect(ratio).toBeLessThanOrEqual(0.95);
    }
  });
});

describe("transitionFor", () => {
  it("returns the spring preset when motion is allowed", () => {
    expect(transitionFor("bouncy", false)).toEqual({ kind: "spring", preset: "bouncy" });
  });

  it("collapses every preset to a fast fade under reduced motion", () => {
    for (const preset of ["snappy", "smooth", "gentle", "bouncy"] as const) {
      expect(transitionFor(preset, true)).toEqual({ kind: "fade", ms: DURATION.fast });
    }
  });
});

describe("press feedback", () => {
  it("shows the ink highlight only while pressed", () => {
    expect(highlightOpacity(true)).toBe(HIGHLIGHT_OPACITY);
    expect(highlightOpacity(false)).toBe(0);
  });

  it("sinks to 0.97", () => {
    expect(PRESS_SCALE).toBe(0.97);
  });
});

describe("staggerDelay", () => {
  it("steps by 40 ms and caps so long lists do not wait", () => {
    expect(staggerDelay(0, false)).toBe(0);
    expect(staggerDelay(3, false)).toBe(120);
    expect(staggerDelay(50, false)).toBe(staggerDelay(8, false));
  });

  it("enters everything at once under reduced motion", () => {
    expect(staggerDelay(5, true)).toBe(0);
  });

  it("rejects negative or fractional indices", () => {
    expect(() => staggerDelay(-1, false)).toThrow(RangeError);
    expect(() => staggerDelay(1.5, false)).toThrow(RangeError);
  });
});

describe("large title collapse", () => {
  it("maps scroll offset to 0..1 progress", () => {
    expect(largeTitleProgress(0)).toBe(0);
    expect(largeTitleProgress(LARGE_TITLE_DISTANCE / 2)).toBe(0.5);
    expect(largeTitleProgress(999)).toBe(1);
    expect(largeTitleProgress(-20)).toBe(0);
  });

  it("interpolates the title size from 34 to 17", () => {
    expect(largeTitleSize(0)).toBe(34);
    expect(largeTitleSize(1)).toBe(17);
    expect(largeTitleSize(0.5)).toBe(25.5);
  });
});

describe("sheet drag-to-dismiss", () => {
  it("never moves the sheet upward", () => {
    expect(sheetDragOffset(-30)).toBe(0);
    expect(sheetDragOffset(30)).toBe(30);
  });

  it("dismisses past 35 % of the height or on a fast flick, otherwise springs back", () => {
    const h = 400;
    expect(shouldDismissSheet(h * DISMISS_FRACTION + 1, 0, h)).toBe(true);
    expect(shouldDismissSheet(40, 0.9, h)).toBe(true);
    expect(shouldDismissSheet(40, 0.1, h)).toBe(false);
    expect(shouldDismissSheet(400, 0, 0)).toBe(false);
  });
});


describe("add-to-cart bump", () => {
  it("swells the add button while bumping and rests it at 1", () => {
    expect(addBumpScale(true, false)).toBe(ADD_BUMP_SCALE);
    expect(addBumpScale(false, false)).toBe(1);
  });

  it("holds still under reduced motion", () => {
    expect(addBumpScale(true, true)).toBe(1);
  });
});

describe("watery motion presets", () => {
  it("squashes on press and rests still under reduced motion", () => {
    expect(jellyScale(true, false)).toEqual({ x: 1.02, y: 0.96 });
    expect(jellyScale(true, true)).toEqual({ x: 1, y: 1 });
    expect(jellyScale(false, false)).toEqual({ x: 1, y: 1 });
  });

  it("ripple grows monotonically from 0 to the full radius and clamps progress", () => {
    expect(rippleRadius(0, 100)).toBe(0);
    expect(rippleRadius(1, 100)).toBeCloseTo(100, 10);
    expect(rippleRadius(0.3, 100)).toBeLessThan(rippleRadius(0.6, 100));
    expect(rippleRadius(2, 100)).toBeCloseTo(100, 10);
    expect(() => rippleRadius(0.5, -1)).toThrow(RangeError);
  });

  it("ripple covers the farthest corner from the touch point", () => {
    expect(rippleMaxRadius(0, 0, 30, 40)).toBeCloseTo(50, 10);
    expect(rippleMaxRadius(15, 20, 30, 40)).toBeCloseTo(Math.hypot(15, 20), 10);
  });

  it("liquid level wobbles around the fill and stays in 0..1", () => {
    expect(liquidLevel(0.5, 0)).toBeCloseTo(0.5, 10);
    expect(liquidLevel(0.5, 0.25)).toBeCloseTo(0.54, 10);
    expect(liquidLevel(1, 0.25)).toBe(1);
    expect(liquidLevel(0, 0.75)).toBe(0);
  });

  it("shimmer sweeps from -width to +width", () => {
    expect(shimmerOffset(0, 120)).toBe(-120);
    expect(shimmerOffset(0.5, 120)).toBe(0);
    expect(shimmerOffset(1, 120)).toBe(120);
    expect(() => shimmerOffset(0.5, 0)).toThrow(RangeError);
  });
});

describe("aurora drift", () => {
  it("keeps every blob period within the 20-40 s band", () => {
    for (let i = 0; i < 12; i += 1) {
      const p = aquaPeriodS(i);
      expect(p).toBeGreaterThanOrEqual(AQUA_PERIOD_S.min);
      expect(p).toBeLessThanOrEqual(AQUA_PERIOD_S.max);
    }
  });

  it("drifts within its amplitude and holds still under reduced motion", () => {
    for (let t = 0; t < 40; t += 0.7) expect(Math.abs(aquaDrift(t, 30, 24))).toBeLessThanOrEqual(24 + 1e-9);
    expect(aquaDrift(7, 30, 24, true)).toBe(0);
    expect(() => aquaDrift(1, 0, 24)).toThrow(RangeError);
  });
});

describe("stack transitions", () => {
  it("slides pushes from the right and modals from the bottom", () => {
    expect(stackAnimation("push", false)).toBe("slide_from_right");
    expect(stackAnimation("modal", false)).toBe("slide_from_bottom");
  });

  it("falls back to a fade under reduced motion", () => {
    expect(stackAnimation("push", true)).toBe("fade");
    expect(stackAnimation("modal", true)).toBe("fade");
  });
});
