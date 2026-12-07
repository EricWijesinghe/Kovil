import { describe, expect, it } from "vitest";
import { MAX_ZOOM, MIN_ZOOM, pinchScale, settleZoom, touchDistance } from "./zoom";

describe("touchDistance", () => {
  it("returns euclidean distance between two touches", () => {
    expect(touchDistance({ pageX: 0, pageY: 0 }, { pageX: 3, pageY: 4 })).toBe(5);
  });
});

describe("pinchScale", () => {
  it("scales proportionally to the finger spread", () => {
    expect(pinchScale(1, 100, 200)).toBe(2);
  });

  it("clamps to the zoom range", () => {
    expect(pinchScale(1, 100, 10_000)).toBe(MAX_ZOOM);
    expect(pinchScale(1, 100, 1)).toBe(MIN_ZOOM);
  });

  it("keeps the start scale when the start distance is degenerate", () => {
    expect(pinchScale(2, 0, 50)).toBe(2);
  });
});

describe("settleZoom", () => {
  it("snaps near-1x back to 1x", () => {
    expect(settleZoom(1.02)).toBe(MIN_ZOOM);
  });

  it("keeps a deliberate zoom", () => {
    expect(settleZoom(2)).toBe(2);
  });
});
