import { describe, expect, it } from "vitest";
import type { SellerDashboardSummary } from "./api";
import { kpiCards, navBadgeCount, statusKey } from "./todayRules";

const summary: SellerDashboardSummary = {
  newOrders: 7,
  shipDue: 3,
  invoiceMissing: 5,
  cancelRequests: 1,
  claims: 2,
  chatAwaitingReply: 4,
};

describe("kpiCards", () => {
  it("follows the prototype order and maps each summary count", () => {
    expect(kpiCards(summary).map((c) => [c.key, c.value])).toEqual([
      ["newOrders", 7],
      ["shipDue", 3],
      ["invoiceMissing", 5],
      ["chatAwaitingReply", 4],
      ["claims", 2],
      ["cancelRequests", 1],
    ]);
  });

  it("marks deadline and reply-waiting cards with their tones", () => {
    const tones = kpiCards(summary).map((c) => c.tone);
    expect(tones).toEqual(["pink", "amber", "default", "pink", "default", "default"]);
  });
});

describe("navBadgeCount", () => {
  it("uses invoice-missing for orders and chat-awaiting-reply for chat", () => {
    expect(navBadgeCount(summary, "orders")).toBe(5);
    expect(navBadgeCount(summary, "chat")).toBe(4);
  });

  it("hides zero counts and a summary that has not loaded yet", () => {
    expect(navBadgeCount({ ...summary, invoiceMissing: 0 }, "orders")).toBeNull();
    expect(navBadgeCount(undefined, "chat")).toBeNull();
  });
});

describe("statusKey", () => {
  it("passes API statuses through and hides unknown enum names", () => {
    expect(statusKey("SHIPPED")).toBe("SHIPPED");
    expect(statusKey("SOMETHING_NEW")).toBe("UNKNOWN");
  });
});
