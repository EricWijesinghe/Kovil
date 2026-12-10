import { describe, expect, it } from "vitest";
import type { SellerDay } from "../dashboard/dashboardApi";
import { bucketLabel, bucketStart, deltaPercent, salesFetchFrom, summarizeSales } from "./salesLogic";

const day = (d: string, gmvKrw: number, orders: number): SellerDay => ({
  day: d, orders, gmvKrw, productViews: 0, addToCarts: 0,
});

describe("sales buckets", () => {
  it("starts weeks on Monday and months on the first", () => {
    expect(bucketStart("week", "2026-12-09")).toBe("2026-12-07");
    expect(bucketStart("week", "2026-12-07")).toBe("2026-12-07");
    expect(bucketStart("month", "2026-12-09")).toBe("2026-12-01");
    expect(bucketStart("day", "2026-12-09")).toBe("2026-12-09");
  });

  it("labels days and weeks MM-DD and months YYYY-MM", () => {
    expect(bucketLabel("day", "2026-12-09")).toBe("12-09");
    expect(bucketLabel("month", "2026-11-01")).toBe("2026-11");
  });

  it("fetches enough history for two periods of each granularity", () => {
    expect(salesFetchFrom("day", "2026-12-09")).toBe("2026-11-12");
    expect(salesFetchFrom("week", "2026-12-09")).toBe("2026-08-24");
    expect(salesFetchFrom("month", "2026-12-09")).toBe("2026-01-01");
  });
});

describe("summarizeSales", () => {
  it("sums daily rows into the last 14 day buckets with zero fill and compares with the period before", () => {
    const daily = [day("2026-12-09", 5_000, 2), day("2026-12-08", 3_000, 1), day("2026-11-20", 2_000, 1)];
    const summary = summarizeSales(daily, "day", "2026-12-09");
    expect(summary.buckets).toHaveLength(14);
    expect(summary.buckets[13]).toEqual({ start: "2026-12-09", gmvKrw: 5_000, orders: 2 });
    expect(summary.buckets[0]?.gmvKrw).toBe(0);
    expect(summary.gmvKrw).toBe(8_000);
    expect(summary.orders).toBe(3);
    expect(summary.prevGmvKrw).toBe(2_000);
    expect(summary.gmvDeltaPct).toBe(300);
    expect(summary.averageOrderKrw).toBe(2_667);
  });

  it("rolls weekly and monthly totals together", () => {
    const daily = [day("2026-12-07", 1_000, 1), day("2026-12-09", 1_000, 1), day("2026-12-01", 500, 1)];
    expect(summarizeSales(daily, "week", "2026-12-09").buckets.at(-1)).toEqual({ start: "2026-12-07", gmvKrw: 2_000, orders: 2 });
    expect(summarizeSales(daily, "month", "2026-12-09").gmvKrw).toBe(2_500);
  });

  it("reports no average and no delta when there were no orders", () => {
    const summary = summarizeSales([], "month", "2026-12-09");
    expect(summary.averageOrderKrw).toBeNull();
    expect(summary.gmvDeltaPct).toBeNull();
    expect(summary.buckets).toHaveLength(6);
  });
});

describe("deltaPercent", () => {
  it("rounds to a whole percent and is null against zero", () => {
    expect(deltaPercent(112, 100)).toBe(12);
    expect(deltaPercent(90, 100)).toBe(-10);
    expect(deltaPercent(5, 0)).toBeNull();
  });
});
