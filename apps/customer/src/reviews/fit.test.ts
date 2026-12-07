import { describe, expect, it } from "vitest";
import { fitShares } from "./fit";

describe("fitShares", () => {
  it("returns zeros when there are no reviews", () => {
    expect(fitShares({ small: 0, trueToSize: 0, large: 0 })).toEqual({ SMALL: 0, TRUE_TO_SIZE: 0, LARGE: 0 });
  });

  it("always sums to 100 with largest-remainder rounding", () => {
    const s = fitShares({ small: 1, trueToSize: 1, large: 1 });
    expect(s.SMALL + s.TRUE_TO_SIZE + s.LARGE).toBe(100);
    expect([s.SMALL, s.TRUE_TO_SIZE, s.LARGE].sort()).toEqual([33, 33, 34]);
  });

  it("maps counts to buckets", () => {
    expect(fitShares({ small: 2, trueToSize: 6, large: 2 })).toEqual({ SMALL: 20, TRUE_TO_SIZE: 60, LARGE: 20 });
  });
});
