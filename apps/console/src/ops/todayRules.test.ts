import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { isIsoDay, seoulToday } from "./todayRules";

describe("seoulToday", () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it("uses the Seoul calendar day, not UTC", () => {
    // 2026-12-08 20:00 UTC is already 2026-12-09 05:00 in Seoul.
    expect(seoulToday(new Date("2026-12-08T20:00:00Z"))).toBe("2026-12-09");
  });

  it("defaults to now", () => {
    vi.setSystemTime(new Date("2026-12-08T01:00:00Z"));
    expect(seoulToday()).toBe("2026-12-08");
  });
});

describe("isIsoDay", () => {
  it("accepts real calendar dates", () => {
    expect(isIsoDay("2026-12-08")).toBe(true);
    expect(isIsoDay("2028-02-29")).toBe(true);
  });

  it("rejects malformed or impossible dates", () => {
    expect(isIsoDay("2026-02-29")).toBe(false);
    expect(isIsoDay("2026-13-01")).toBe(false);
    expect(isIsoDay("12/08/2026")).toBe(false);
    expect(isIsoDay("")).toBe(false);
  });
});
