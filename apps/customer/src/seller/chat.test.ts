import { describe, expect, it } from "vitest";
import { CHAT_BODY_MAX, bubbleSide, bubbleText, validateReplyBody } from "./chat";

describe("validateReplyBody", () => {
  it("blocks blank and whitespace-only replies", () => {
    expect(validateReplyBody("")).toBe("sellerChat.errors.bodyRequired");
    expect(validateReplyBody("   ")).toBe("sellerChat.errors.bodyRequired");
  });

  it("accepts a reply at the cap and flags one over it", () => {
    expect(validateReplyBody("a".repeat(CHAT_BODY_MAX))).toBeNull();
    expect(validateReplyBody("a".repeat(CHAT_BODY_MAX + 1))).toBe("sellerChat.errors.bodyTooLong");
  });
});

describe("bubbleSide", () => {
  it("puts the seller's own messages on the right and buyer messages on the left", () => {
    expect(bubbleSide({ senderId: 7 }, "7")).toBe("own");
    expect(bubbleSide({ senderId: 3 }, "7")).toBe("other");
  });
});

describe("bubbleText", () => {
  const translated = { body: "Is it restocked?", originalBody: "재입고 되나요?" };

  it("shows the Korean translation by default and the original on request", () => {
    expect(bubbleText(translated, false)).toBe("Is it restocked?");
    expect(bubbleText(translated, true)).toBe("재입고 되나요?");
  });

  it("falls back to the body when there is no original (own message or untranslated)", () => {
    expect(bubbleText({ body: "Thanks", originalBody: null }, true)).toBe("Thanks");
  });
});
