import { describe, expect, it } from "vitest";
import { ADMIN_LABEL_KEY, CHAT_BODY_MAX, SELLER_CHAT_LANG, bubbleSide, bubbleText, isAdminMessage, validateReplyBody } from "./chat";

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

describe("seller chat language", () => {
  it("reads buyer messages in Korean", () => {
    expect(SELLER_CHAT_LANG).toBe("ko");
  });

  it("shows the translation unless the original is toggled on", () => {
    const translated = { body: "배송은 오늘 출발해요.", originalBody: "We ship today." };
    expect(bubbleText(translated, false)).toBe("배송은 오늘 출발해요.");
    expect(bubbleText(translated, true)).toBe("We ship today.");
  });

  it("falls back to the body when there is no translation", () => {
    expect(bubbleText({ body: "Hi", originalBody: null }, true)).toBe("Hi");
  });
});
