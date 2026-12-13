import { describe, expect, it } from "vitest";
import { effectiveTone, openTaskCount, parseSummary, todayTiles, type DashboardSummary } from "./todayModel";

const summary: DashboardSummary = {
  newOrders: 7,
  shipDue: 3,
  invoiceMissing: 5,
  cancelRequests: 0,
  claims: 2,
  chatAwaitingReply: 4,
  deletedProducts: 1,
};

describe("parseSummary", () => {
  it("accepts the contract body", () => {
    expect(parseSummary({ ...summary, extra: "ignored" })).toEqual(summary);
  });

  it("fails closed on missing, negative or fractional counts", () => {
    expect(parseSummary(null)).toBeNull();
    expect(parseSummary({ ...summary, claims: undefined })).toBeNull();
    expect(parseSummary({ ...summary, claims: -1 })).toBeNull();
    expect(parseSummary({ ...summary, shipDue: 1.5 })).toBeNull();
    expect(parseSummary({ ...summary, deletedProducts: -1 })).toBeNull();
  });

  it("reads a body from before deletedProducts existed as zero deleted products", () => {
    const older: Record<string, number> = { ...summary };
    delete older.deletedProducts;
    expect(parseSummary(older)).toEqual({ ...summary, deletedProducts: 0 });
  });
});

describe("todayTiles", () => {
  it("follows the prototype s-today-mobile order and opens the matching seller list", () => {
    const tiles = todayTiles(summary);
    expect(tiles.map((t) => t.key)).toEqual(["newOrders", "shipDue", "invoiceMissing", "chatAwaitingReply", "claims", "deletedProducts"]);
    expect(tiles.map((t) => t.href)).toEqual([
      "/seller/orders",
      "/seller/orders",
      "/seller/orders",
      "/seller/chat",
      "/seller/returns",
      "/seller/products?tab=DELETED",
    ]);
    expect(tiles.every((t) => t.href.startsWith("/seller/"))).toBe(true);
  });

  it("adds a cancel-request tile only while there are cancel requests", () => {
    const tiles = todayTiles({ ...summary, cancelRequests: 2 });
    expect(tiles.at(-1)).toMatchObject({ key: "cancelRequests", value: 2, href: "/seller/orders/cancel-requests" });
  });

  it("colours only numbers that need action; deleted products are red", () => {
    const [newOrders, shipDue, invoiceMissing, , , deleted] = todayTiles(summary);
    expect(effectiveTone(newOrders!)).toBe("pink");
    expect(effectiveTone(shipDue!)).toBe("amber");
    expect(effectiveTone(invoiceMissing!)).toBe("default");
    expect(effectiveTone(deleted!)).toBe("red");
    expect(effectiveTone({ ...newOrders!, value: 0 })).toBe("default");
    expect(effectiveTone({ ...deleted!, value: 0 })).toBe("default");
  });
});

describe("openTaskCount", () => {
  it("adds the work items; shipDue overlaps new and missing-tracking orders so it is not added", () => {
    expect(openTaskCount(summary)).toBe(7 + 5 + 4 + 2 + 0 + 1);
  });
});
