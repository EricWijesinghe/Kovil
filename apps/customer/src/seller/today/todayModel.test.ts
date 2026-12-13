import { describe, expect, it } from "vitest";
import { effectiveTone, openTaskCount, parseSummary, todayTiles, type DashboardSummary } from "./todayModel";

const summary: DashboardSummary = { newOrders: 7, shipDue: 3, invoiceMissing: 5, cancelRequests: 0, claims: 2, chatAwaitingReply: 4 };

describe("parseSummary", () => {
  it("accepts the contract body", () => {
    expect(parseSummary({ ...summary, extra: "ignored" })).toEqual(summary);
  });

  it("fails closed on missing, negative or fractional counts", () => {
    expect(parseSummary(null)).toBeNull();
    expect(parseSummary({ ...summary, claims: undefined })).toBeNull();
    expect(parseSummary({ ...summary, claims: -1 })).toBeNull();
    expect(parseSummary({ ...summary, shipDue: 1.5 })).toBeNull();
  });
});

describe("todayTiles", () => {
  it("follows the prototype order and opens the matching seller list", () => {
    const tiles = todayTiles(summary);
    expect(tiles.map((t) => t.key)).toEqual(["newOrders", "shipDue", "invoiceMissing", "chatAwaitingReply", "claims", "cancelRequests"]);
    expect(tiles.map((t) => t.href)).toEqual([
      "/seller/orders",
      "/seller/orders",
      "/seller/orders",
      "/seller/chat",
      "/seller/returns",
      "/seller/orders/cancel-requests",
    ]);
    expect(tiles.every((t) => t.href.startsWith("/seller/"))).toBe(true);
  });

  it("colours only numbers that need action", () => {
    const [newOrders, shipDue, , , , cancel] = todayTiles(summary);
    expect(effectiveTone(newOrders!)).toBe("pink");
    expect(effectiveTone(shipDue!)).toBe("amber");
    expect(effectiveTone(cancel!)).toBe("default");
    expect(effectiveTone({ ...newOrders!, value: 0 })).toBe("default");
  });
});

describe("openTaskCount", () => {
  it("adds the work items; shipDue overlaps new and missing-tracking orders so it is not added", () => {
    expect(openTaskCount(summary)).toBe(7 + 5 + 4 + 2 + 0);
  });
});
