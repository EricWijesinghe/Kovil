import { describe, expect, it } from "vitest";
import { CHAT_BODY_MAX, FREQUENT_REPLY_IDS, appendReply, bubbleSide, validateReplyBody } from "./chat";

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

describe("appendReply", () => {
  it("uses the reply as the draft when nothing is typed", () => {
    expect(appendReply("", "Restock soon.")).toBe("Restock soon.");
    expect(appendReply("   ", "Restock soon.")).toBe("Restock soon.");
  });

  it("keeps typed text and adds the reply on a new line", () => {
    expect(appendReply("Hello there  \n", "Restock soon.")).toBe("Hello there\nRestock soon.");
  });
});

describe("FREQUENT_REPLY_IDS", () => {
  it("lists the four prototype chips", () => {
    expect(FREQUENT_REPLY_IDS).toEqual(["restock", "measure", "shipping", "exchange"]);
  });
});

describe("bubbleSide", () => {
  it("puts the seller's own messages on the right and buyer messages on the left", () => {
    expect(bubbleSide({ senderId: 7 }, "7")).toBe("own");
    expect(bubbleSide({ senderId: 3 }, "7")).toBe("other");
  });
});
