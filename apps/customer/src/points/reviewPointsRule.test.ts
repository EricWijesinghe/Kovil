import { describe, expect, it } from "vitest";
import { DEFAULT_REVIEW_POINTS_RULE as RULE, reviewPoints, reviewRuleParams } from "./reviewPointsRule";

describe("reviewPoints (improvement report 관-02)", () => {
  it("pays 5% of the paid amount, capped at 1,000P", () => {
    expect(reviewPoints(RULE, 12_000, false, 20)).toBe(600);
    expect(reviewPoints(RULE, 50_000, true, 40)).toBe(1_000);
  });

  it("needs the text minimum unless a photo comes with a purchase at or above the floor", () => {
    expect(reviewPoints(RULE, 9_999, true, 0)).toBe(0);
    expect(reviewPoints(RULE, 9_999, false, 20)).toBe(499);
    expect(reviewPoints(RULE, 10_000, true, 0)).toBe(500);
    expect(reviewPoints(RULE, 10_000, false, 19)).toBe(0);
  });

  it("earns nothing on a zero or unknown amount", () => {
    expect(reviewPoints(RULE, 0, true, 40)).toBe(0);
  });

  it("formats the copy params", () => {
    expect(reviewRuleParams(RULE)).toEqual({ rate: 5, max: "1,000" });
  });
});
