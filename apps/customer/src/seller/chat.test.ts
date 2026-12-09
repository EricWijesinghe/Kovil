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
  const buyer = { senderId: 3, body: "Is it restocked?", translatedBody: "재입고 되나요?" };

  it("shows the Korean translation of a buyer message with the original behind a tap", () => {
    expect(bubbleText(buyer, "7")).toEqual({ text: "재입고 되나요?", original: "Is it restocked?" });
  });

  it("shows buyer text as is when no translation exists", () => {
    expect(bubbleText({ ...buyer, translatedBody: null }, "7")).toEqual({ text: "Is it restocked?", original: null });
  });

  it("never swaps the seller's own message for a translation", () => {
    expect(bubbleText({ senderId: 7, body: "재입고 예정이에요.", translatedBody: "Restocks soon." }, "7")).toEqual({
      text: "재입고 예정이에요.",
      original: null,
    });
  });
});
