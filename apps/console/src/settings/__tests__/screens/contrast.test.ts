import { describe, expect, it } from "vitest";
import { canSave, contrastRatio, pairBadge, parseHex } from "../../screens/contrast";

describe("contrast badges", () => {
  it("black on white is 21:1", () => {
    expect(contrastRatio(parseHex("#000000"), parseHex("#ffffff"))).toBeCloseTo(21, 5);
  });

  it("passes AA text at 4.5:1 and fails just below", () => {
    expect(pairBadge("ok", "#767676", "#ffffff").pass).toBe(true);
    expect(pairBadge("low", "#777777", "#ffffff").pass).toBe(false);
  });

  it("uses the unrounded ratio for pass/fail", () => {
    const raw = contrastRatio(parseHex("#777777"), parseHex("#ffffff"));
    expect(raw).toBeLessThan(4.5);
    expect(pairBadge("edge", "#777777", "#ffffff").ratio).toBeLessThan(4.5);
  });

  it("applies the UI threshold of 3:1 when asked", () => {
    expect(pairBadge("ui", "#808080", "#ffffff", 3).pass).toBe(true);
    expect(pairBadge("ui-text", "#808080", "#ffffff").pass).toBe(false);
  });

  it("blocks save when any pair fails", () => {
    const badges = [pairBadge("a", "#000000", "#ffffff"), pairBadge("b", "#dddddd", "#ffffff")];
    expect(canSave(badges)).toBe(false);
    expect(canSave(badges.slice(0, 1))).toBe(true);
  });

  it("rejects non-hex colours", () => {
    expect(() => parseHex("rgb(0,0,0)")).toThrow("unsupported colour");
  });
});
