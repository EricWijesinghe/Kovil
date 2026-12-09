import { describe, expect, it } from "vitest";
import type { SellerOrder } from "../../api/commerceTypes";
import type { Payout } from "../../api/sellerMoney";
import type { SellerDay } from "./dashboardApi";
import { barPercents, bucketLabel, bucketSeries, dailyPoints, dailySeries, dayWindow, hasSales, lowStockRows, payoutTotals, shipQueue, sparklineSvg, tickIndexes } from "./logic";

const day = (d: string, orders: number, gmvKrw: number): SellerDay => ({ day: d, orders, gmvKrw, productViews: 0, addToCarts: 0 });

describe("dayWindow", () => {
  it("returns an inclusive window ending today", () => {
    expect(dayWindow(7, "2026-12-08")).toEqual({ from: "2026-12-02", to: "2026-12-08" });
  });

  it("crosses month boundaries for 30 days", () => {
    expect(dayWindow(30, "2026-03-01")).toEqual({ from: "2026-01-31", to: "2026-03-01" });
  });
});

describe("dailySeries", () => {
  it("fills missing days with zero in window order", () => {
    const window = { from: "2026-12-01", to: "2026-12-04" };
    const daily = [day("2026-12-02", 3, 300), day("2026-12-04", 1, 50)];
    expect(dailySeries(daily, window, (d) => d.orders)).toEqual([0, 3, 0, 1]);
  });
});

describe("payoutTotals", () => {
  it("sums pending states and sent separately", () => {
    const payouts = [
      { status: "PROPOSED", amountKrw: 100 },
      { status: "APPROVED", amountKrw: 200 },
      { status: "SENT", amountKrw: 400 },
      { status: "FAILED", amountKrw: 800 },
    ] as Payout[];
    expect(payoutTotals(payouts)).toEqual({ pendingKrw: 300, sentKrw: 400 });
  });
});

describe("shipQueue", () => {
  it("keeps only PAID and PREPARING orders", () => {
    const orders = [{ id: "a", status: "PAID" }, { id: "b", status: "PREPARING" }, { id: "c", status: "SHIPPED" }] as SellerOrder[];
    expect(shipQueue(orders).map((o) => o.id)).toEqual(["a", "b"]);
  });
});

describe("lowStockRows", () => {
  it("lists variants at or under the threshold, lowest first", () => {
    const products = [
      { id: "p1", title: "Shirt", variants: [{ id: "v1", size: "M", color: "black", stock: 5 }, { id: "v2", size: "L", color: "black", stock: 0 }] },
      { id: "p2", title: "Coat", variants: [{ id: "v3", size: "S", color: "navy", stock: 2 }] },
    ] as never;
    expect(lowStockRows(products, 3).map((r) => r.variantId)).toEqual(["v2", "v3"]);
  });
});

describe("sparklineSvg", () => {
  it("draws a flat midline when there is no variation", () => {
    expect(sparklineSvg([0, 0], "#fff")).toContain('d="M0.0,32.0 L240.0,32.0"');
  });

  it("maps the maximum to the top padding", () => {
    expect(sparklineSvg([0, 10], "#fff")).toContain('d="M0.0,60.0 L240.0,4.0"');
  });
});

describe("barPercents", () => {
  it("scales each value against the window maximum", () => {
    expect(barPercents([0, 50, 100, 25])).toEqual([0, 50, 100, 25]);
  });

  it("returns zeros when every value is zero", () => {
    expect(barPercents([0, 0, 0])).toEqual([0, 0, 0]);
  });

  it("returns an empty list for an empty window", () => {
    expect(barPercents([])).toEqual([]);
  });
});

describe("hasSales", () => {
  it("is false for an all-zero window and true once any day has sales", () => {
    expect(hasSales([0, 0])).toBe(false);
    expect(hasSales([0, 1])).toBe(true);
  });
});

describe("bucketSeries", () => {
  const points = [
    { day: "2026-12-06", value: 1 }, // Sunday, belongs to the week that starts 2026-11-30
    { day: "2026-12-07", value: 2 }, // Monday
    { day: "2026-12-13", value: 4 },
    { day: "2026-12-31", value: 8 },
    { day: "2027-01-01", value: 16 },
  ];

  it("keeps one bucket per day for the day grain", () => {
    expect(bucketSeries(points, "day")).toHaveLength(5);
  });

  it("groups into ISO weeks that start on Monday", () => {
    expect(bucketSeries(points, "week")).toEqual([
      { start: "2026-11-30", value: 1 },
      { start: "2026-12-07", value: 6 },
      { start: "2026-12-28", value: 24 },
    ]);
  });

  it("groups by calendar month", () => {
    expect(bucketSeries(points, "month")).toEqual([
      { start: "2026-12-01", value: 15 },
      { start: "2027-01-01", value: 16 },
    ]);
  });
});

describe("bucketLabel", () => {
  it("shows month-day for day and week, year-month for month", () => {
    expect(bucketLabel("2026-12-07", "week")).toBe("12-07");
    expect(bucketLabel("2026-12-01", "month")).toBe("2026-12");
  });
});

describe("tickIndexes", () => {
  it("labels every bar when there are seven or fewer", () => {
    expect(tickIndexes(3)).toEqual([0, 1, 2]);
  });

  it("labels first, middle and last bar for longer series", () => {
    expect(tickIndexes(30)).toEqual([0, 14, 29]);
  });
});

describe("dailyPoints", () => {
  it("keeps the day key next to each value", () => {
    const window = { from: "2026-12-01", to: "2026-12-02" };
    expect(dailyPoints([day("2026-12-02", 3, 300)], window, (d) => d.gmvKrw)).toEqual([
      { day: "2026-12-01", value: 0 },
      { day: "2026-12-02", value: 300 },
    ]);
  });
});
