import { describe, expect, it } from "vitest";
import { MIN_USE_POINTS, maxRedeemable, parsePoints, redeemError } from "./pointsMath";

describe("maxRedeemable", () => {
  it("is the balance when the balance is under half the items total", () => {
    expect(maxRedeemable(2400, 99900)).toBe(2400);
  });

  it("is half the items total when the balance is larger", () => {
    expect(maxRedeemable(20000, 10001)).toBe(5000);
  });
});

describe("redeemError", () => {
  it("rejects amounts under the 1,000P minimum", () => {
    expect(MIN_USE_POINTS).toBe(1000);
    expect(redeemError(800, 2400, 99900)).toBe("BELOW_MIN");
    expect(redeemError(999, 2400, 99900)).toBe("BELOW_MIN");
  });

  it("accepts the minimum and any whole amount in range", () => {
    expect(redeemError(1000, 2400, 99900)).toBeNull();
    expect(redeemError(2400, 2400, 99900)).toBeNull();
  });

  it("rejects more than the balance and more than half the order", () => {
    expect(redeemError(2500, 2400, 99900)).toBe("INSUFFICIENT");
    expect(redeemError(2001, 10000, 4000)).toBe("ABOVE_CAP");
    expect(redeemError(2000, 10000, 4000)).toBeNull();
  });

  it("treats zero as no amount entered", () => {
    expect(redeemError(0, 2400, 99900)).toBeNull();
  });
});

describe("parsePoints", () => {
  it("keeps digits only, so every amount is a whole-point step", () => {
    expect(parsePoints("1,2a3")).toBe(123);
    expect(parsePoints("")).toBe(0);
  });
});
