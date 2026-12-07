import { describe, expect, it } from "vitest";
import type { FunnelStep } from "../api/analytics";
import { barHeights, percentLabel, stepRate } from "./funnelRules";

const STEPS: FunnelStep[] = [
  { eventType: "PRODUCT_VIEW", events: 900, sessions: 400 },
  { eventType: "ADD_TO_CART", events: 120, sessions: 100 },
  { eventType: "CHECKOUT_START", events: 50, sessions: 0 },
  { eventType: "PURCHASE", events: 30, sessions: 25 },
];

describe("funnelRules", () => {
  it("computes step-to-step rate and null for the first step or a zero denominator", () => {
    expect(stepRate(STEPS, 0)).toBeNull();
    expect(stepRate(STEPS, 1)).toBeCloseTo(0.25);
    expect(stepRate(STEPS, 2)).toBe(0); // 0 of 100 sessions is a real 0%, not missing data
    expect(stepRate(STEPS, 3)).toBeNull();
  });

  it("scales bars so the largest session count fills the height", () => {
    expect(barHeights(STEPS, 200)).toEqual([200, 50, 0, 13]);
    expect(barHeights([], 200)).toEqual([]);
  });

  it("formats percentages with one decimal and a dash for null", () => {
    expect(percentLabel(0.237)).toBe("23.7%");
    expect(percentLabel(null)).toBe("—");
  });
});
