import { describe, expect, it } from "vitest";
import { dueLabel, dueState, periodSince, searchParam, tabCount } from "./orderListRules";

const NOW = new Date("2026-12-07T03:00:00Z"); // Mon 12:00 KST

describe("periodSince", () => {
  it("subtracts whole days and leaves 전체 unfiltered", () => {
    expect(periodSince("7d", NOW)).toBe("2026-11-30T03:00:00.000Z");
    expect(periodSince("30d", NOW)).toBe("2026-11-07T03:00:00.000Z");
    expect(periodSince("all", NOW)).toBeUndefined();
  });
});

describe("searchParam", () => {
  it("trims, drops blanks and caps the length", () => {
    expect(searchParam("  KV-1 ")).toBe("KV-1");
    expect(searchParam("   ")).toBeUndefined();
    expect(searchParam("x".repeat(120))).toHaveLength(100);
  });
});

describe("tabCount", () => {
  const counts = { paid: 3, preparing: 2, shipped: 5, delivered: 1, cancelRequests: 4 };
  it("maps each tab to its counter", () => {
    expect(tabCount(counts, "paid")).toBe(3);
    expect(tabCount(counts, "invoice")).toBe(2);
    expect(tabCount(counts, "cancels")).toBe(4);
  });
  it("is null while loading or for unknown tabs", () => {
    expect(tabCount(undefined, "paid")).toBeNull();
    expect(tabCount(counts, "toString")).toBeNull();
  });
});

describe("dueState", () => {
  it("flags past, same KST day, and later deadlines", () => {
    expect(dueState("2026-12-07T01:00:00Z", NOW)).toBe("overdue");
    expect(dueState("2026-12-07T14:00:00Z", NOW)).toBe("today"); // 23:00 KST
    expect(dueState("2026-12-07T15:30:00Z", NOW)).toBe("later"); // next KST day
  });
});

describe("dueLabel", () => {
  it("formats in KST", () => {
    expect(dueLabel("2026-12-07T01:00:00Z")).toBe("12/07 10:00");
  });
});
