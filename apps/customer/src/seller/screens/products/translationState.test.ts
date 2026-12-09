import { describe, expect, it } from "vitest";
import { replaceImage, skippedImage, titleEnError, TITLE_MAX } from "./translationState";

const img = (position: number, status: "TRANSLATED" | "NONE" = "NONE") => ({
  position, url: `https://cdn.example.com/${position}.jpg`, translatedUrl: status === "TRANSLATED" ? "https://cdn.example.com/t.jpg" : null, status,
});

describe("titleEnError", () => {
  it("accepts a non-blank name up to the server limit", () => {
    expect(titleEnError("  Wool coat  ")).toBeNull();
    expect(titleEnError("a".repeat(TITLE_MAX))).toBeNull();
  });

  it("rejects blank and over-long names", () => {
    expect(titleEnError("   ")).toBe("titleInvalid");
    expect(titleEnError("a".repeat(TITLE_MAX + 1))).toBe("titleInvalid");
  });
});

describe("image list updates", () => {
  it("replaces only the re-translated position and keeps order", () => {
    const next = replaceImage([img(0), img(1)], img(1, "TRANSLATED"));
    expect(next.map((i) => i.status)).toEqual(["NONE", "TRANSLATED"]);
  });

  it("marks a skipped image unavailable with no translated url", () => {
    expect(skippedImage(img(0, "TRANSLATED"))).toMatchObject({ translatedUrl: null, status: "UNAVAILABLE" });
  });
});
