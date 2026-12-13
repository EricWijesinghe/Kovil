import { describe, expect, it } from "vitest";
import { alertTileSpecs } from "./alertTileSpecs";

const kpis = {
  delayedReplyChats: 6, helpRequests: 3, trackingAnomalies: 11, reportedPosts: 4, sellerApplications: 2,
  productsToday: 214, productsTouchedToday: 12, productsReviewedPct: 38, autoHiddenPosts: 1,
  trackingMissingEntry: 5, trackingNotCollected: 4, trackingOther: 2, rejectionAppeals: 2,
};
const all = { products: true, chats: true, claims: true, invoices: true };

describe("alertTileSpecs", () => {
  it("keeps the prototype order and targets", () => {
    const tiles = alertTileSpecs(kpis, all);
    expect(tiles.map((t) => t.id)).toEqual(["products", "chats", "claims", "invoices", "posts", "applications"]);
    expect(tiles[0]?.to).toBe("/products/today");
    expect(tiles.find((t) => t.id === "invoices")?.to).toBe("/orders");
  });

  it("colours overdue chats and help claims pink and invoice anomalies amber", () => {
    const tone = Object.fromEntries(alertTileSpecs(kpis, all).map((t) => [t.id, t.tone]));
    expect(tone).toEqual({ products: "plain", chats: "pink", claims: "pink", invoices: "amber", posts: "plain", applications: "plain" });
  });

  it("adds the seller-rejection appeal count under the help-claim tile", () => {
    const claims = alertTileSpecs(kpis, all).find((t) => t.id === "claims");
    expect(claims?.sub).toEqual({ key: "dash.kpi.rejectionAppealsSub", params: { count: 2 } });
  });

  it("drops tiles whose widget the caller cannot read", () => {
    const ids = alertTileSpecs(kpis, { products: false, chats: true, claims: false, invoices: false }).map((t) => t.id);
    expect(ids).toEqual(["chats", "posts", "applications"]);
  });
});
