import { describe, expect, it } from "vitest";
import { byOldestBreach, canJoinChat, hoursSinceDelay } from "./chatEscalationRules";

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

describe("canJoinChat", () => {
  it("offers the join until an admin has joined", () => {
    expect(canJoinChat({ adminJoined: false })).toBe(true);
    expect(canJoinChat({ adminJoined: true })).toBe(false);
  });
});
