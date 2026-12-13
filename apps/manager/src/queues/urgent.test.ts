import { describe, expect, it } from "vitest";
import type { DashboardKpis } from "../api/staff";
import { queueCards, urgentTotal } from "./urgent";

const kpis: DashboardKpis = {
  delayedReplyChats: 6,
  helpRequests: 3,
  trackingAnomalies: 11,
  reportedPosts: 4,
  sellerApplications: 2,
  productsToday: 200,
  productsTouchedToday: 214,
  productsReviewedPct: 38,
  autoHiddenPosts: 1,
  trackingMissingEntry: 5,
  trackingNotCollected: 4,
  trackingOther: 2,
};

describe("queueCards", () => {
  it("shows the six prototype dashboard cards in order", () => {
    const cards = queueCards(kpis, "STAFF");
    expect(cards.map((c) => c.key)).toEqual([
      "productsToday",
      "delayedChats",
      "helpClaims",
      "tracking",
      "reportedPosts",
      "sellerApplications",
    ]);
    expect(cards.find((c) => c.key === "productsToday")?.count).toBe(214);
  });

  it("totals only urgent queues for the badge", () => {
    expect(urgentTotal(queueCards(kpis, "ADMIN"))).toBe(6 + 3 + 4);
  });

  it("hides cards the role cannot open", () => {
    expect(queueCards(kpis, "CUSTOMER")).toEqual([]);
  });
});
