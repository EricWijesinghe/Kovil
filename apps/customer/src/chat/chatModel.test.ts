import { describe, expect, it } from "vitest";
import { avatarLetter, bubbleText, threadTitle } from "./chatModel";

describe("bubbleText", () => {
  const translated = { body: "재입고 됐어요", translatedBody: "It is restocked" };

  it("shows the translated copy of the other side by default and the original on request", () => {
    expect(bubbleText(translated, false, false)).toEqual({ shown: "It is restocked", original: "재입고 됐어요", canToggle: true });
    expect(bubbleText(translated, false, true).shown).toBe("재입고 됐어요");
  });

  it("never translates or toggles the reader's own messages", () => {
    expect(bubbleText(translated, true, false)).toEqual({ shown: "재입고 됐어요", original: "재입고 됐어요", canToggle: false });
  });

  it("has nothing to toggle when no copy exists or the copy equals the original", () => {
    expect(bubbleText({ body: "Hi", translatedBody: null }, false, false)).toMatchObject({ shown: "Hi", canToggle: false });
    expect(bubbleText({ body: "OK", translatedBody: "OK" }, false, false)).toMatchObject({ canToggle: false });
  });
});

describe("threadTitle and avatarLetter", () => {
  it("falls back when the shop name is missing or blank", () => {
    expect(threadTitle({ sellerName: " MIXXO " }, "Seller")).toBe("MIXXO");
    expect(threadTitle({ sellerName: "  " }, "Seller")).toBe("Seller");
    expect(threadTitle({ sellerName: null }, "Seller")).toBe("Seller");
  });

  it("uses the first character upper-cased and a dot for empty names", () => {
    expect(avatarLetter("dear.min")).toBe("D");
    expect(avatarLetter("   ")).toBe("•");
  });
});
