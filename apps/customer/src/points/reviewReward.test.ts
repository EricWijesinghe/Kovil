import { describe, expect, it } from "vitest";
import { reviewRewardMax } from "./reviewReward";

describe("reviewRewardMax", () => {
  it("is 5% of the paid amount, rounded down", () => {
    expect(reviewRewardMax(9_990)).toBe(499);
    expect(reviewRewardMax(15_000)).toBe(750);
  });

  it("caps at 1,000P", () => {
    expect(reviewRewardMax(79_920)).toBe(1_000);
  });

  it("is 0 for nothing paid", () => {
    expect(reviewRewardMax(0)).toBe(0);
    expect(reviewRewardMax(-5)).toBe(0);
  });
});
