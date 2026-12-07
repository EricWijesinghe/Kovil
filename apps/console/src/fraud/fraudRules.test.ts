import { describe, expect, it } from "vitest";
import { canDecide, defaultBriefDay, riskBand } from "./fraudRules";

describe("fraudRules", () => {
  it("allows decisions only on OPEN items", () => {
    expect(canDecide("OPEN")).toBe(true);
    expect(canDecide("APPROVED")).toBe(false);
    expect(canDecide("BLOCKED")).toBe(false);
  });

  it("maps scores to bands at the server thresholds", () => {
    expect(riskBand(49)).toBe("low");
    expect(riskBand(50)).toBe("medium");
    expect(riskBand(80)).toBe("high");
  });

  it("defaults the brief to yesterday in Seoul", () => {
    expect(defaultBriefDay(new Date("2026-12-07T01:00:00Z"))).toBe("2026-12-06");
  });
});
