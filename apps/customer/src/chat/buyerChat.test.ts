import { describe, expect, it } from "vitest";
import { CHAT_BODY_MAX } from "../seller/chat";
import { MAX_CHAT_PHOTOS, counterpartInitial, isEscalated, validateBuyerDraft } from "./buyerChat";

describe("validateBuyerDraft", () => {
  it("blocks an empty draft with no photos", () => {
    expect(validateBuyerDraft("   ", 0)).toBe("buyerChat.errors.empty");
  });

  it("allows a photo-only message", () => {
    expect(validateBuyerDraft("", 1)).toBeNull();
  });

  it("caps text length and photo count", () => {
    expect(validateBuyerDraft("a".repeat(CHAT_BODY_MAX), 0)).toBeNull();
    expect(validateBuyerDraft("a".repeat(CHAT_BODY_MAX + 1), 0)).toBe("buyerChat.errors.tooLong");
    expect(validateBuyerDraft("hi", MAX_CHAT_PHOTOS)).toBeNull();
    expect(validateBuyerDraft("hi", MAX_CHAT_PHOTOS + 1)).toBe("buyerChat.errors.tooManyPhotos");
  });
});

describe("isEscalated", () => {
  it("is true only when the seller reply clock has breached", () => {
    expect(isEscalated({ delayedAt: "2026-12-09T01:00:00Z" })).toBe(true);
    expect(isEscalated({ delayedAt: null })).toBe(false);
  });
});

describe("counterpartInitial", () => {
  it("uses the uppercased first letter of the name", () => {
    expect(counterpartInitial("  mixxo")).toBe("M");
    expect(counterpartInitial("")).toBe("");
  });
});
