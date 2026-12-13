import { describe, expect, it } from "vitest";
import { supportReplyBy } from "./productInquiry";

describe("supportReplyBy", () => {
  it("is 24 hours after the escalation", () => {
    expect(supportReplyBy({ delayedAt: "2026-12-14T01:00:00Z" })?.toISOString()).toBe("2026-12-15T01:00:00.000Z");
  });

  it("is null while the thread is not escalated", () => {
    expect(supportReplyBy({ delayedAt: null })).toBeNull();
  });

  it("is null for an unreadable timestamp", () => {
    expect(supportReplyBy({ delayedAt: "not a date" })).toBeNull();
  });
});
