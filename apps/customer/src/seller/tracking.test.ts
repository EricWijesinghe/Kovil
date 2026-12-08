import { describe, expect, it } from "vitest";
import { COURIER_CODES, UNDO_WINDOW_MS, isUndoOpen, isValidTrackingNumber, undoSecondsLeft } from "./tracking";

const SHIPPED = Date.parse("2026-01-01T00:00:00Z");

describe("isValidTrackingNumber", () => {
  it("accepts alphanumeric and hyphen numbers of 4 to 40 characters", () => {
    expect(isValidTrackingNumber("1234-5678")).toBe(true);
    expect(isValidTrackingNumber("  ABCD  ")).toBe(true);
  });

  it("rejects too short, too long and symbol-bearing numbers", () => {
    expect(isValidTrackingNumber("123")).toBe(false);
    expect(isValidTrackingNumber("A".repeat(41))).toBe(false);
    expect(isValidTrackingNumber("12 34")).toBe(false);
    expect(isValidTrackingNumber("12/34/56")).toBe(false);
  });
});

describe("undo window", () => {
  it("is open right after shipping and until 30 minutes", () => {
    expect(isUndoOpen(SHIPPED, SHIPPED)).toBe(true);
    expect(isUndoOpen(SHIPPED, SHIPPED + UNDO_WINDOW_MS - 1)).toBe(true);
  });

  it("closes at exactly 30 minutes and never opens before shipping", () => {
    expect(isUndoOpen(SHIPPED, SHIPPED + UNDO_WINDOW_MS)).toBe(false);
    expect(isUndoOpen(SHIPPED, SHIPPED - 1)).toBe(false);
  });

  it("counts down whole seconds and stops at zero", () => {
    expect(undoSecondsLeft(SHIPPED, SHIPPED)).toBe(30 * 60);
    expect(undoSecondsLeft(SHIPPED, SHIPPED + UNDO_WINDOW_MS + 5000)).toBe(0);
  });
});

describe("courier chips", () => {
  it("lists the registry codes the server accepts", () => {
    expect(COURIER_CODES).toContain("cj_logistics");
    expect(COURIER_CODES).toHaveLength(8);
  });
});
