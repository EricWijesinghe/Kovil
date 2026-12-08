import { describe, expect, it } from "vitest";
import { bubbleText, isTranslated } from "./bubble";
import type { ChatMessage } from "./types";

const translated: ChatMessage = {
  id: "m1",
  side: "seller",
  sentAt: "2026-12-08T05:20:00Z",
  text: "Yes, restocked on Dec 12.",
  original: { locale: "ko", text: "12월 12일 재입고 예정이에요." },
};
const plain: ChatMessage = { id: "m2", side: "buyer", sentAt: "2026-12-08T05:21:00Z", text: "Hi" };

describe("bubbleText", () => {
  it("shows the translation by default", () => {
    expect(bubbleText(translated, false)).toBe("Yes, restocked on Dec 12.");
  });

  it("shows the original when toggled on", () => {
    expect(bubbleText(translated, true)).toBe("12월 12일 재입고 예정이에요.");
  });

  it("ignores the toggle for messages without an original", () => {
    expect(bubbleText(plain, true)).toBe("Hi");
  });
});

describe("isTranslated", () => {
  it("is true only when an original differs from the shown text", () => {
    expect(isTranslated(translated)).toBe(true);
    expect(isTranslated(plain)).toBe(false);
    expect(isTranslated({ ...plain, original: { locale: "en", text: "Hi" } })).toBe(false);
  });
});
