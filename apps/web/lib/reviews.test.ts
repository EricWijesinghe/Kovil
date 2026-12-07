import { describe, expect, it } from "vitest";
import { toReviewSummary } from "./reviews";

describe("toReviewSummary", () => {
  it("accepts a summary with no reviews", () => {
    const raw = { averageRating: null, count: 0, fit: { small: 0, trueToSize: 0, large: 0 } };
    expect(toReviewSummary(raw)).toEqual(raw);
  });

  it("coerces bad numbers to safe defaults", () => {
    expect(toReviewSummary({ averageRating: "4", count: NaN, fit: { small: 2 } })).toEqual({
      averageRating: null,
      count: 0,
      fit: { small: 2, trueToSize: 0, large: 0 },
    });
  });

  it("rejects payloads without a fit object", () => {
    expect(toReviewSummary({ averageRating: 4, count: 1 })).toBeNull();
    expect(toReviewSummary("nope")).toBeNull();
  });
});
