import { describe, expect, it } from "vitest";
import { daysUntil } from "./logic";

describe("daysUntil", () => {
  const now = Date.parse("2026-12-09T00:00:00Z");

  it("counts whole days ahead, rounding partial days up", () => {
    expect(daysUntil("2027-01-08T00:00:00Z", now)).toBe(30);
    expect(daysUntil("2026-12-10T12:00:00Z", now)).toBe(2);
  });

  it("never goes negative once the change has started", () => {
    expect(daysUntil("2026-12-01T00:00:00Z", now)).toBe(0);
  });
});
