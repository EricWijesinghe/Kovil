import { describe, expect, it } from "vitest";
import { failReasonKey } from "./failReason";

describe("failReasonKey", () => {
  it("maps refused cards and limits to their reasons", () => {
    expect(failReasonKey("REJECT_CARD_COMPANY")).toBe("order.failReason.card");
    expect(failReasonKey("EXCEED_MAX_DAILY_PAYMENT_COUNT")).toBe("order.failReason.limit");
  });

  it("falls back to the generic reason for unknown or missing codes", () => {
    expect(failReasonKey("SOMETHING_NEW")).toBe("order.failReason.other");
    expect(failReasonKey(undefined)).toBe("order.failReason.other");
  });
});
