import { describe, expect, it } from "vitest";
import { feeChange, warningPercent } from "./noticeLogic";

describe("feeChange", () => {
  it("classifies increases and cuts against the previous rate", () => {
    expect(feeChange({ previousRateBp: 300, rateBp: 400 })).toBe("INCREASE");
    expect(feeChange({ previousRateBp: 340, rateBp: 320 })).toBe("DECREASE");
    expect(feeChange({ previousRateBp: 300, rateBp: 300 })).toBe("UNCHANGED");
    expect(feeChange({ previousRateBp: null, rateBp: 300 })).toBe("UNCHANGED");
  });
});

describe("warningPercent", () => {
  it("fills by count over threshold and clamps to 0 to 100", () => {
    expect(warningPercent(1, 3)).toBe(33);
    expect(warningPercent(3, 3)).toBe(100);
    expect(warningPercent(5, 3)).toBe(100);
    expect(warningPercent(0, 3)).toBe(0);
    expect(warningPercent(2, 0)).toBe(100);
  });
});
