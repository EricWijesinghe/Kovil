import { describe, expect, it } from "vitest";
import type { SellerOrder } from "../../api/commerceTypes";
import type { Payout } from "../../api/sellerMoney";
import type { SellerDay } from "./dashboardApi";
import {
  barPercents,
  dailySeries,
  dayWindow,
  deadlineCounts,
  hasSales,
  lowStockRows,
  payoutTotals,
  shipQueue,
  sparklineSvg,
  todayTiles,
} from "./logic";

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

describe("deadlineCounts", () => {
  const now = Date.parse("2026-12-08T12:00:00Z");
  const order = (id: string, status: SellerOrder["status"], shipDueAt: string | null): SellerOrder =>
    ({ id, status, subtotalKrw: 0, items: [], shipment: null, shipDueAt }) as SellerOrder;

  it("counts ship-queue orders due within a day and past their deadline", () => {
    const orders = [
      order("a", "PAID", "2026-12-08T18:00:00Z"),
      order("b", "PREPARING", "2026-12-07T00:00:00Z"),
      order("c", "PAID", "2026-12-12T00:00:00Z"),
      order("d", "SHIPPED", "2026-12-07T00:00:00Z"),
    ];
    expect(deadlineCounts(orders, now)).toEqual({ soon: 1, overdue: 1 });
  });

  it("is zero when no order carries a deadline", () => {
    expect(deadlineCounts([order("a", "PAID", null)], now)).toEqual({ soon: 0, overdue: 0 });
  });
});

describe("todayTiles", () => {
  it("counts new paid orders and preparing orders without a tracking number", () => {
    const orders = [
      { status: "PAID", shipment: null },
      { status: "PREPARING", shipment: null },
      { status: "PREPARING", shipment: { carrier: "CJ", trackingNo: "1" } },
    ] as unknown as SellerOrder[];
    const tiles = todayTiles(orders, 2, 1);
    expect(tiles.map((x) => [x.key, x.count])).toEqual([
      ["newOrders", 1],
      ["invoiceMissing", 1],
      ["questions", 2],
      ["lowStock", 1],
    ]);
  });

  it("marks only tiles that need the seller to act as actionable, and only when non-zero", () => {
    expect(todayTiles([], 0, 4).map((x) => x.actionable)).toEqual([false, false, false, false]);
    expect(todayTiles([], 3, 0).find((x) => x.key === "questions")?.actionable).toBe(true);
  });

  it("routes each tile to the list that resolves it", () => {
    expect(todayTiles([], 0, 0).map((x) => x.route)).toEqual([
      "/(seller)/orders",
      "/(seller)/orders",
      "/(seller)/qna",
      "/(seller)/products",
    ]);
  });
});
