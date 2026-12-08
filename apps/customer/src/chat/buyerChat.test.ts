import { describe, expect, it } from "vitest";
import type { ChatMessageView } from "../api/sellerChat";
import { SELLER_REPLY_WINDOW_MS, canShowOriginal, isSellerReplyDelayed } from "./buyerChat";

const BUYER = "10";
const NOW = Date.parse("2026-12-09T12:00:00Z");

function msg(senderId: number, createdAt: string, body = "text"): ChatMessageView {
  return { id: `${senderId}-${createdAt}`, threadId: "t", senderId, body, originalBody: body, translated: false, createdAt };
}

describe("isSellerReplyDelayed", () => {
  it("is delayed when the buyer's last message is a full window old with no reply", () => {
    const old = new Date(NOW - SELLER_REPLY_WINDOW_MS).toISOString();
    expect(isSellerReplyDelayed([msg(10, old)], BUYER, NOW)).toBe(true);
  });

  it("is not delayed inside the window", () => {
    const recent = new Date(NOW - SELLER_REPLY_WINDOW_MS + 60_000).toISOString();
    expect(isSellerReplyDelayed([msg(10, recent)], BUYER, NOW)).toBe(false);
  });

  it("is not delayed once the seller has replied after the buyer", () => {
    const old = new Date(NOW - 2 * SELLER_REPLY_WINDOW_MS).toISOString();
    const later = new Date(NOW - SELLER_REPLY_WINDOW_MS).toISOString();
    expect(isSellerReplyDelayed([msg(10, old), msg(20, later)], BUYER, NOW)).toBe(false);
  });

  it("is delayed again when the buyer writes a new message the seller has not answered", () => {
    const seller = new Date(NOW - 3 * SELLER_REPLY_WINDOW_MS).toISOString();
    const buyer = new Date(NOW - SELLER_REPLY_WINDOW_MS).toISOString();
    expect(isSellerReplyDelayed([msg(20, seller), msg(10, buyer)], BUYER, NOW)).toBe(true);
  });

  it("is never delayed for an empty thread or one with no buyer message", () => {
    expect(isSellerReplyDelayed([], BUYER, NOW)).toBe(false);
    expect(isSellerReplyDelayed([msg(20, new Date(0).toISOString())], BUYER, NOW)).toBe(false);
  });
});

describe("canShowOriginal", () => {
  it("offers the original only for a translated message whose text differs", () => {
    expect(canShowOriginal({ translated: true, originalBody: "안녕", body: "Hello" })).toBe(true);
    expect(canShowOriginal({ translated: false, originalBody: "Hello", body: "Hello" })).toBe(false);
    expect(canShowOriginal({ translated: true, originalBody: "Hello", body: "Hello" })).toBe(false);
  });
});
