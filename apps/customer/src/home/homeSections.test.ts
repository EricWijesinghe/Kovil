import { describe, expect, it } from "vitest";
import { BANNER_MAX, TOP_GRID, bannerPhotos, homeSections, splitFeed } from "./homeSections";

const p = (id: string, thumbnailUrl?: string) => ({ id, thumbnailUrl });

describe("home sections (prototype c-home / c-home-guest, DF P2-1)", () => {
  it("members see Picked for you, Trending OOTD, More for you", () => {
    expect(homeSections(true)).toEqual({ top: "homeHw.pickedForYou", bottom: "homeHw.moreForYou" });
  });

  it("guests see Trending now, Trending OOTD, New this week", () => {
    expect(homeSections(false)).toEqual({ top: "homeHw.trendingNow", bottom: "homeHw.newThisWeek" });
  });

  it("splits the feed into a 6-tile top grid and the rest", () => {
    const items = Array.from({ length: 10 }, (_, i) => p(String(i)));
    const { top, rest } = splitFeed(items);
    expect(top.map((x) => x.id)).toEqual(["0", "1", "2", "3", "4", "5"]);
    expect(rest).toHaveLength(10 - TOP_GRID);
  });
});

describe("bannerPhotos (DF P0-6/7: photos only, hide when none)", () => {
  it("keeps only items with a photo, at most 12", () => {
    const items = [p("a", "u1"), p("b"), p("c", ""), ...Array.from({ length: 20 }, (_, i) => p(`x${i}`, `x${i}`))];
    const photos = bannerPhotos(items);
    expect(photos[0]).toEqual({ productId: "a", uri: "u1" });
    expect(photos.some((b) => b.productId === "b" || b.productId === "c")).toBe(false);
    expect(photos).toHaveLength(BANNER_MAX);
  });

  it("is empty when no item has a photo, so the banner is hidden", () => {
    expect(bannerPhotos([p("a"), p("b")])).toEqual([]);
  });
});
