import { describe, expect, it } from "vitest";
import { tileBadges } from "./productTileModel";

describe("tileBadges", () => {
  it("shows no badge on a plain product", () => {
    expect(tileBadges({})).toEqual([]);
  });

  it("shows BEST and NEW independently, BEST first", () => {
    expect(tileBadges({ isBest: true })).toEqual(["best"]);
    expect(tileBadges({ isNew: true })).toEqual(["new"]);
    expect(tileBadges({ isBest: true, isNew: true })).toEqual(["best", "new"]);
  });

  it("tags explore-feed items as discover", () => {
    expect(tileBadges({ source: "EXPLORATION", isNew: true })).toEqual(["discover", "new"]);
  });
});
