import { describe, expect, it } from "vitest";
import { formatFeeBp, warningMeter } from "./noticesRules";

describe("warningMeter", () => {
  it("shows progress toward the exposure-block threshold", () => {
    expect(warningMeter(1, 3)).toEqual({ count: 1, threshold: 3, percent: 33, remaining: 2 });
  });

  it("clamps at 100 once the threshold is reached or passed", () => {
    expect(warningMeter(5, 3)).toMatchObject({ percent: 100, remaining: 0 });
  });

  it("treats a negative count as zero and guards a zero threshold", () => {
    expect(warningMeter(-2, 3)).toMatchObject({ count: 0, percent: 0 });
    expect(warningMeter(0, 0)).toMatchObject({ threshold: 1, percent: 0 });
  });
});

describe("formatFeeBp", () => {
  it("drops trailing zeros from basis points", () => {
    expect(formatFeeBp(400)).toBe("4");
    expect(formatFeeBp(320)).toBe("3.2");
  });
});
