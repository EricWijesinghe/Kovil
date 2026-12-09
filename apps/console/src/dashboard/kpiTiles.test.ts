import { describe, expect, it } from "vitest";
import { exceptionTiles, headlineTiles } from "./kpiTiles";
import type { KpiSummary } from "../api/types";

const K: KpiSummary = {
  pendingProducts: 38, liveProducts: 1284, pendingSellers: 6, activeUsers: 9412, newSignupsToday: 57, paidGmvTodayKrw: 4820000,
};

describe("exceptionTiles", () => {
  it("opens the review lists for waiting products and sellers", () => {
    const tiles = exceptionTiles(K);
    expect(tiles.map((x) => [x.id, x.value, x.to])).toEqual([
      ["pendingProducts", 38, "/review"],
      ["pendingSellers", 6, "/seller-applications"],
    ]);
  });
});

describe("headlineTiles", () => {
  it("includes today's paid value and new signups, each tappable", () => {
    const tiles = headlineTiles(K);
    expect(tiles.find((x) => x.id === "paidGmvToday")).toMatchObject({ value: 4820000, format: "krw", to: "/orders" });
    expect(tiles.find((x) => x.id === "newSignupsToday")).toMatchObject({ value: 57, format: "count", to: "/users" });
    expect(tiles.every((x) => x.to.startsWith("/"))).toBe(true);
  });
});
