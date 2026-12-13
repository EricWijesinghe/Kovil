import { describe, expect, it } from "vitest";
import { BUDGET_MAX_KRW, BUDGET_MIN_KRW, BUDGET_STEP_KRW, moveThumb, positionOf, valueAt } from "./budgetRange";

describe("budget range slider", () => {
  it("maps a touch position to a snapped KRW value", () => {
    expect(valueAt(0, 300)).toBe(BUDGET_MIN_KRW);
    expect(valueAt(300, 300)).toBe(BUDGET_MAX_KRW);
    expect(valueAt(-20, 300)).toBe(BUDGET_MIN_KRW);
    expect(valueAt(999, 300)).toBe(BUDGET_MAX_KRW);
    expect(valueAt(150, 300) % BUDGET_STEP_KRW).toBe(0);
  });

  it("maps a value back to a fraction of the track", () => {
    expect(positionOf(BUDGET_MIN_KRW)).toBe(0);
    expect(positionOf(BUDGET_MAX_KRW)).toBe(1);
  });

  it("keeps the low thumb below the high thumb by one step", () => {
    const range = { minKrw: 30_000, maxKrw: 90_000 };
    expect(moveThumb(range, "min", 120_000)).toEqual({ minKrw: 80_000, maxKrw: 90_000 });
    expect(moveThumb(range, "max", 10_000)).toEqual({ minKrw: 30_000, maxKrw: 40_000 });
    expect(moveThumb(range, "min", 50_000)).toEqual({ minKrw: 50_000, maxKrw: 90_000 });
  });
});
