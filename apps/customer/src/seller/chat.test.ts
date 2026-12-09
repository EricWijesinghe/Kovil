import { describe, expect, it } from "vitest";
import { ADMIN_LABEL_KEY, CHAT_BODY_MAX, bubbleSide, isAdminMessage, validateReplyBody } from "./chat";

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

describe("admin messages", () => {
  it("labels only messages posted by a Kovil admin", () => {
    expect(isAdminMessage({ fromAdmin: true })).toBe(true);
    expect(isAdminMessage({ fromAdmin: false })).toBe(false);
    expect(isAdminMessage({})).toBe(false);
    expect(ADMIN_LABEL_KEY).toBe("chat.adminLabel");
  });
});
