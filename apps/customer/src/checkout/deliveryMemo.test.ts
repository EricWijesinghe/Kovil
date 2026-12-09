import { describe, expect, it } from "vitest";
import { ENTRANCE_PATTERN, toDeliveryNote } from "./deliveryMemo";

describe("toDeliveryNote", () => {
  it("omits the note when nothing is chosen", () => {
    expect(toDeliveryNote([], "  ")).toBeUndefined();
  });

  it("sends chip codes and a trimmed entrance code", () => {
    expect(toDeliveryNote(["LEAVE_AT_DOOR"], " 1234# ")).toEqual({ memoCodes: ["LEAVE_AT_DOOR"], entranceCode: "1234#" });
    expect(toDeliveryNote(["CALL_BEFORE_DELIVERY"], "")).toEqual({ memoCodes: ["CALL_BEFORE_DELIVERY"], entranceCode: null });
  });
});

describe("ENTRANCE_PATTERN", () => {
  it("allows up to 20 letters, digits, * and #", () => {
    expect(ENTRANCE_PATTERN.test("A1*#")).toBe(true);
    expect(ENTRANCE_PATTERN.test("12 34")).toBe(false);
    expect(ENTRANCE_PATTERN.test("1".repeat(21))).toBe(false);
  });
});
