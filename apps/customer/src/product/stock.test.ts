import { describe, expect, it } from "vitest";
import { LOW_STOCK_THRESHOLD, stockState } from "./stock";

describe("stockState", () => {
  it("reports out at zero and below", () => {
    expect(stockState(0)).toBe("out");
    expect(stockState(-1)).toBe("out");
  });

  it("reports low up to and including the threshold", () => {
    expect(stockState(1)).toBe("low");
    expect(stockState(LOW_STOCK_THRESHOLD)).toBe("low");
  });

  it("reports in above the threshold", () => {
    expect(stockState(LOW_STOCK_THRESHOLD + 1)).toBe("in");
  });
});
