import { describe, expect, it } from "vitest";
import { CHAT_BODY_MAX, QUICK_REPLY_LIMIT, QUICK_REPLY_MAX, bubbleSide, validateQuickReply, validateReplyBody } from "./chat";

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

describe("validateQuickReply", () => {
  it("blocks blank saved replies", () => {
    expect(validateQuickReply("  ", 0)).toBe("sellerChat.quickReplies.errors.required");
  });

  it("accepts a reply at the cap and flags one over it", () => {
    expect(validateQuickReply("a".repeat(QUICK_REPLY_MAX), 0)).toBeNull();
    expect(validateQuickReply("a".repeat(QUICK_REPLY_MAX + 1), 0)).toBe("sellerChat.quickReplies.errors.tooLong");
  });

  it("refuses a new reply once the seller has the maximum saved", () => {
    expect(validateQuickReply("hi", QUICK_REPLY_LIMIT - 1)).toBeNull();
    expect(validateQuickReply("hi", QUICK_REPLY_LIMIT)).toBe("sellerChat.quickReplies.errors.limit");
  });
});
