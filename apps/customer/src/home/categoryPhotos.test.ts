import { describe, expect, it } from "vitest";
import { categoriesWithPhoto } from "./categoryPhotos";

const CATS = [{ id: "tops" }, { id: "bottoms" }, { id: "outer" }];

describe("categoriesWithPhoto", () => {
  it("drops categories without a photo", () => {
    const photos: Record<string, string> = { tops: "https://img/tops.jpg", outer: "https://img/outer.jpg" };
    expect(categoriesWithPhoto(CATS, (id) => photos[id]).map((c) => c.id)).toEqual(["tops", "outer"]);
  });

  it("is empty when no category has a photo", () => {
    expect(categoriesWithPhoto(CATS, () => undefined)).toEqual([]);
  });
});
