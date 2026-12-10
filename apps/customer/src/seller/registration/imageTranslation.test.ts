import { describe, expect, it } from "vitest";
import { imageStatusKey, replaceImage, shownTranslation } from "./imageTranslation";

const item = (imageId: number, status: "TRANSLATED" | "UNAVAILABLE" | "SKIPPED" | null, translatedUrl: string | null = null) => ({
  imageId, sourceUrl: `https://cdn/o${imageId}.jpg`, translatedUrl, status,
});

describe("image translation status", () => {
  it("maps each status to its label key (needs check is UNAVAILABLE)", () => {
    expect(imageStatusKey({ status: "TRANSLATED" })).toBe("seller.reg.image.done");
    expect(imageStatusKey({ status: "UNAVAILABLE" })).toBe("seller.reg.image.needsCheck");
    expect(imageStatusKey({ status: "SKIPPED" })).toBe("seller.reg.image.skipped");
    expect(imageStatusKey({ status: null })).toBe("seller.reg.image.pending");
  });

  it("shows the original when there is no translated picture", () => {
    expect(shownTranslation(item(1, "UNAVAILABLE"))).toBe("https://cdn/o1.jpg");
    expect(shownTranslation(item(1, "TRANSLATED", "https://cdn/o1-en.jpg"))).toBe("https://cdn/o1-en.jpg");
  });

  it("replaces only the answered image in the list", () => {
    const list = [item(1, null), item(2, null)];
    expect(replaceImage(list, item(2, "SKIPPED"))).toEqual([item(1, null), item(2, "SKIPPED")]);
  });
});
