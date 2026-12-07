import { describe, expect, it } from "vitest";
import { DURATION, HIGHLIGHT_OPACITY, SPRING, SPRING_PRESETS, highlightOpacity, transitionFor } from "./motion";

describe("spring presets", () => {
  it("keeps the legacy SPRING export equal to the smooth preset", () => {
    expect(SPRING).toEqual(SPRING_PRESETS.smooth);
  });

  it("orders damping so bouncy is the least damped", () => {
    expect(SPRING_PRESETS.bouncy.damping).toBeLessThan(SPRING_PRESETS.smooth.damping);
    expect(SPRING_PRESETS.smooth.damping).toBeLessThan(SPRING_PRESETS.snappy.damping);
  });
});

describe("transitionFor", () => {
  it("returns the spring preset when motion is allowed", () => {
    expect(transitionFor("bouncy", false)).toEqual({ kind: "spring", preset: "bouncy" });
  });

  it("collapses every preset to a fast fade under reduced motion", () => {
    for (const preset of ["snappy", "smooth", "bouncy"] as const) {
      expect(transitionFor(preset, true)).toEqual({ kind: "fade", ms: DURATION.fast });
    }
  });
});

describe("highlightOpacity", () => {
  it("shows the highlight only while pressed", () => {
    expect(highlightOpacity(true)).toBe(HIGHLIGHT_OPACITY);
    expect(highlightOpacity(false)).toBe(0);
  });
});
