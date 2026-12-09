import { describe, expect, it } from "vitest";
import { CHAT_BODY_MAX, bubbleSide, hasAdminJoined, senderLabelKey, validateReplyBody } from "./chat";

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

describe("admin join label", () => {
  it("labels only admin messages", () => {
    expect(senderLabelKey({ fromAdmin: true })).toBe("sellerChat.adminLabel");
    expect(senderLabelKey({ fromAdmin: false })).toBeNull();
  });

  it("reports a joined admin once any message is from one", () => {
    expect(hasAdminJoined([{ fromAdmin: false }])).toBe(false);
    expect(hasAdminJoined([{ fromAdmin: false }, { fromAdmin: true }])).toBe(true);
  });
});
