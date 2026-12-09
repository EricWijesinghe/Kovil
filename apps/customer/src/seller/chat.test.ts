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
  const buyer = { senderId: 3, body: "재입고 되나요?", originalBody: "Is it restocked?" };

  it("shows the Korean text of a buyer message with the original behind a tap", () => {
    expect(bubbleText(buyer, "7")).toEqual({ text: "재입고 되나요?", original: "Is it restocked?" });
  });

  it("shows buyer text as is when the server kept no original", () => {
    expect(bubbleText({ ...buyer, originalBody: null }, "7")).toEqual({ text: "재입고 되나요?", original: null });
  });

  it("never shows an original for the seller's own message", () => {
    expect(bubbleText({ senderId: 7, body: "재입고 예정이에요.", originalBody: null }, "7")).toEqual({
      text: "재입고 예정이에요.",
      original: null,
    });
  });
});
