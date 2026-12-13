import { describe, expect, it } from "vitest";
import type { SalesDay } from "./settlementApi";
import { addDays, barHeights, bucketKey, bucketSeries, formatRateBp, netLinePayable, payoutLabel, rangeEndingOn, salesWindow, scheduledKrw } from "./settlementRules";

const day = (d: string, gmvKrw: number, orders = 1): SalesDay => ({ day: d, gmvKrw, orders, productViews: 0, addToCarts: 0 });

describe("date windows", () => {
  it("steps back across month and year boundaries without DST drift", () => {
    expect(addDays("2027-01-01", -1)).toBe("2026-12-31");
    expect(addDays("2026-03-01", -1)).toBe("2026-02-28");
  });

  it("returns an inclusive range ending today", () => {
    expect(rangeEndingOn("2026-12-10", 14)).toEqual({ from: "2026-11-27", to: "2026-12-10" });
  });

  it("uses a longer window for coarser granularities", () => {
    expect(salesWindow("day", "2026-12-10").from).toBe("2026-11-27");
    expect(salesWindow("week", "2026-12-10").from).toBe("2026-09-18");
    expect(salesWindow("month", "2026-12-10").from).toBe("2026-06-11");
  });
});

describe("bucketKey", () => {
  it("maps a day to itself, its Monday, or its month", () => {
    expect(bucketKey("2026-12-10", "day")).toBe("2026-12-10");
    expect(bucketKey("2026-12-10", "week")).toBe("2026-12-07");
    expect(bucketKey("2026-12-13", "week")).toBe("2026-12-07");
    expect(bucketKey("2026-12-10", "month")).toBe("2026-12");
  });
});

describe("bucketSeries", () => {
  it("fills empty days and sums into weekly buckets", () => {
    const range = { from: "2026-12-07", to: "2026-12-13" };
    const buckets = bucketSeries([day("2026-12-07", 100, 2), day("2026-12-09", 50)], "week", range);

    expect(buckets).toEqual([{ key: "2026-12-07", gmvKrw: 150, orders: 3 }]);
  });

  it("returns zero buckets for an empty feed", () => {
    const buckets = bucketSeries([], "day", { from: "2026-12-01", to: "2026-12-02" });

    expect(buckets.map((b) => b.gmvKrw)).toEqual([0, 0]);
  });
});

describe("barHeights", () => {
  it("scales to the largest bucket and is zero when all are empty", () => {
    const buckets = [
      { key: "a", gmvKrw: 50, orders: 0 },
      { key: "b", gmvKrw: 100, orders: 0 },
    ];

    expect(barHeights(buckets)).toEqual([50, 100]);
    expect(barHeights([{ key: "a", gmvKrw: 0, orders: 0 }])).toEqual([0]);
  });
});

describe("settlement money", () => {
  it("treats expected as including released payable", () => {
    expect(scheduledKrw(900, 600)).toBe(300);
    expect(scheduledKrw(100, 200)).toBe(0);
  });

  it("nets refunds out of a line payable and never goes below zero", () => {
    expect(netLinePayable(61_051, 1_000)).toBe(60_051);
    expect(netLinePayable(500, 900)).toBe(0);
  });

  it("formats basis points as a percent label", () => {
    expect(formatRateBp(300)).toBe("3");
    expect(formatRateBp(340)).toBe("3.4");
    expect(formatRateBp(150)).toBe("1.5");
  });
});

describe("payoutLabel", () => {
  it("shows a bank-confirmed payout as paid", () => {
    expect(payoutLabel("COMPLETED")).toEqual({ key: "settle.payoutPaid", tone: "green" });
  });

  it("shows a sent transfer as in flight, not pending", () => {
    expect(payoutLabel("SENT")).toEqual({ key: "settle.payoutSending", tone: "blue" });
  });

  it("keeps proposed and approved payouts scheduled", () => {
    expect(payoutLabel("PROPOSED").key).toBe("settle.payoutPending");
    expect(payoutLabel("APPROVED").key).toBe("settle.payoutPending");
  });

  it("flags failed and rejected payouts", () => {
    expect(payoutLabel("FAILED")).toEqual({ key: "settle.payoutFailed", tone: "amber" });
    expect(payoutLabel("REJECTED")).toEqual({ key: "settle.payoutRejected", tone: "grey" });
  });

  it("never treats the non-existent PAID status as paid", () => {
    expect(payoutLabel("PAID").key).toBe("settle.payoutPending");
  });
});
