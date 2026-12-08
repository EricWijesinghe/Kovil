import { describe, expect, it } from "vitest";
import { nationalityBarPercent } from "./nationalityRules";

describe("nationalityBarPercent", () => {
  it("scales a 0..1 share to a percentage", () => {
    expect(nationalityBarPercent(0.237)).toBe("23.7%");
  });

  it("clamps out-of-range shares to the track", () => {
    expect(nationalityBarPercent(1.4)).toBe("100.0%");
    expect(nationalityBarPercent(-0.2)).toBe("0.0%");
  });
});
