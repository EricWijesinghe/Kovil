import { describe, expect, it } from "vitest";
import { ADMIN_REPLY_MAX, adminReplyProblem, byOldestBreach, hoursSinceDelay } from "./chatEscalationRules";

const NOW = Date.parse("2026-12-10T00:00:00Z");

describe("hoursSinceDelay", () => {
  it("floors elapsed whole hours", () => {
    expect(hoursSinceDelay("2026-12-09T20:30:00Z", NOW)).toBe(3);
  });

  it("never goes negative for a breach timestamp in the future", () => {
    expect(hoursSinceDelay("2026-12-10T01:00:00Z", NOW)).toBe(0);
  });
});

describe("byOldestBreach", () => {
  it("orders by delayedAt ascending without mutating the input", () => {
    const rows = [
      { id: "b", delayedAt: "2026-12-09T10:00:00Z" },
      { id: "a", delayedAt: "2026-12-08T10:00:00Z" },
    ];
    const sorted = byOldestBreach(rows);
    expect(sorted.map((r) => r.id)).toEqual(["a", "b"]);
    expect(rows[0]?.id).toBe("b");
  });
});

describe("adminReplyProblem", () => {
  it("rejects a blank reply", () => {
    expect(adminReplyProblem("   ")).toBe("chatDeadline.reply.empty");
  });

  it("rejects a reply over the 2000-character backend limit", () => {
    expect(adminReplyProblem("a".repeat(ADMIN_REPLY_MAX + 1))).toBe("chatDeadline.reply.tooLong");
  });

  it("accepts a trimmed reply within the limit", () => {
    expect(adminReplyProblem("  We are checking with the seller.  ")).toBeNull();
    expect(adminReplyProblem("a".repeat(ADMIN_REPLY_MAX))).toBeNull();
  });
});
