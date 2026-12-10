import { describe, expect, it } from "vitest";
import { daysSince, pointsStillHeld } from "./ootdReward";

const NOW = Date.parse("2026-12-09T12:00:00Z");
const daysAgo = (n: number) => new Date(NOW - n * 86_400_000).toISOString();

describe("daysSince", () => {
  it("counts whole days and never goes negative", () => {
    expect(daysSince(daysAgo(12), NOW)).toBe(12);
    expect(daysSince(new Date(NOW + 5_000).toISOString(), NOW)).toBe(0);
  });
});

describe("pointsStillHeld", () => {
  it("holds OOTD points inside the 30-day window and not after", () => {
    expect(pointsStillHeld({ kind: "OOTD", createdAt: daysAgo(12) }, NOW, 30)).toBe(true);
    expect(pointsStillHeld({ kind: "OOTD", createdAt: daysAgo(31) }, NOW, 30)).toBe(false);
  });

  it("never holds points for questions", () => {
    expect(pointsStillHeld({ kind: "QUESTION", createdAt: daysAgo(1) }, NOW, 30)).toBe(false);
  });
});
