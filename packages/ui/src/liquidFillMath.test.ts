import { describe, expect, it } from "vitest";
import { surfaceY, wavePath } from "./liquidFillMath";

describe("surfaceY", () => {
  it("maps level 0 to the bottom edge and level 1 to the top", () => {
    expect(surfaceY(0, 24)).toBe(24);
    expect(surfaceY(1, 24)).toBe(0);
    expect(surfaceY(0.5, 24)).toBe(12);
  });

  it("clamps levels outside 0..1", () => {
    expect(surfaceY(-1, 24)).toBe(24);
    expect(surfaceY(2, 24)).toBe(0);
  });

  it("rejects a non-positive size", () => {
    expect(() => surfaceY(0.5, 0)).toThrow(RangeError);
  });
});

describe("wavePath", () => {
  const base = { width: 24, surfaceY: 12, bottomY: 24, amplitude: 0, phase: 0 };

  it("is flat at the surface when amplitude is zero", () => {
    const d = wavePath(base);
    expect(d.startsWith("M0.00 12.00")).toBe(true);
    expect(d).toContain("L24.00 12.00");
    expect(d.endsWith("L24 24L0 24Z")).toBe(true);
  });

  it("starts on the surface and peaks at a quarter period", () => {
    const d = wavePath({ ...base, amplitude: 2, samples: 4 });
    // x = 6 is a quarter period: sin(pi/2) = 1, so the crest sits 2 px below the surface line.
    expect(d).toContain("L6.00 14.00");
    expect(d.startsWith("M0.00 12.00")).toBe(true);
  });

  it("shifts the wave by phase, so a full-cycle shift matches the unshifted path", () => {
    const a = wavePath({ ...base, amplitude: 2, period: 24, phase: 0 });
    const b = wavePath({ ...base, amplitude: 2, period: 24, phase: 1 });
    expect(b).toBe(a);
  });

  it("rejects non-positive width and period", () => {
    expect(() => wavePath({ ...base, width: 0 })).toThrow(RangeError);
    expect(() => wavePath({ ...base, period: 0 })).toThrow(RangeError);
  });
});
