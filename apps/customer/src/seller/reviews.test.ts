import { describe, expect, it } from "vitest";
import { REPLY_MAX, canReply, validateReply } from "./reviews";

describe("canReply", () => {
  it("allows replies only on published reviews", () => {
    expect(canReply({ status: "PUBLISHED" })).toBe(true);
    expect(canReply({ status: "HIDDEN" })).toBe(false);
  });
});

describe("validateReply", () => {
  it("rejects blank replies", () => {
    expect(validateReply("  \n")).toBe("sellerOps.errors.replyRequired");
  });

  it("accepts a reply at the cap and flags one over it", () => {
    expect(validateReply("x".repeat(REPLY_MAX))).toBeNull();
    expect(validateReply("x".repeat(REPLY_MAX + 1))).toBe("sellerOps.errors.replyTooLong");
  });
});
