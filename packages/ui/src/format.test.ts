import { describe, expect, it } from "vitest";
import { formatKrw, savePct } from "./format";
import { PRESS_SCALE, motionDuration, pressScale } from "./motion";

describe("formatKrw", () => {
  it("groups thousands with a won sign", () => {
    expect(formatKrw(0)).toBe("₩0");
    expect(formatKrw(990)).toBe("₩990");
    expect(formatKrw(1234567)).toBe("₩1,234,567");
  });

  it("rejects fractional amounts", () => {
    expect(() => formatKrw(10.5)).toThrow(RangeError);
  });
});

describe("savePct", () => {
  it("returns whole percent off compare-at", () => {
    expect(savePct({ priceKrw: 7900, compareAtKrw: 10000 })).toBe(21);
  });

  it("returns 0 without a real saving", () => {
    expect(savePct({ priceKrw: 10000 })).toBe(0);
    expect(savePct({ priceKrw: 10000, compareAtKrw: 9000 })).toBe(0);
  });
});

describe("motion", () => {
  it("collapses durations under reduced motion", () => {
    expect(motionDuration(true, 260)).toBe(0);
    expect(motionDuration(false, 260)).toBe(260);
  });

  it("does not scale pressed controls when reduced", () => {
    expect(pressScale(true, false)).toBe(PRESS_SCALE);
    expect(pressScale(true, true)).toBe(1);
    expect(pressScale(false, false)).toBe(1);
  });
});
