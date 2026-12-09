import { describe, expect, it } from "vitest";
import { seriesPoints, trendMax } from "./trendGeometry";

describe("trend geometry", () => {
  it("spreads points across the width and inverts Y so zero sits at the bottom", () => {
    expect(seriesPoints([0, 4], 4, 100, 100, 10)).toBe("10.0,90.0 90.0,10.0");
  });

  it("keeps a flat scale for an all-zero trend", () => {
    const zero = [{ date: "2026-12-09", delayedReplyChats: 0, helpRequests: 0, reportedPosts: 0, sellerApplications: 0 }];
    expect(trendMax(zero)).toBe(1);
  });

  it("takes the maximum across every series", () => {
    const trend = [{ date: "d", delayedReplyChats: 2, helpRequests: 7, reportedPosts: 1, sellerApplications: 3 }];
    expect(trendMax(trend)).toBe(7);
  });
});
