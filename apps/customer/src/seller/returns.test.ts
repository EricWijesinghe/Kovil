import { describe, expect, it } from "vitest";
import { REASON_MAX, REJECT_PRESET_IDS, awaitsReturn, canDecide, canInspect, canSubmitReject, validateInspectionNote, validateRejectReason } from "./returns";

describe("return decisions", () => {
  it("allows approve/reject only while REQUESTED", () => {
    expect(canDecide({ status: "REQUESTED" })).toBe(true);
    expect(canDecide({ status: "APPROVED" })).toBe(false);
  });

  it("shows the awaiting-return state only after approval", () => {
    expect(awaitsReturn({ status: "APPROVED" })).toBe(true);
    expect(awaitsReturn({ status: "REQUESTED" })).toBe(false);
  });

  it("allows inspection only after RECEIVED", () => {
    expect(canInspect({ status: "RECEIVED" })).toBe(true);
    expect(canInspect({ status: "REQUESTED" })).toBe(false);
  });
});

describe("validateRejectReason", () => {
  it("rejects blank and whitespace-only reasons", () => {
    expect(validateRejectReason("   ")).toBe("sellerOps.errors.reasonRequired");
  });

  it("accepts a reason at the cap and flags one over it", () => {
    expect(validateRejectReason("a".repeat(REASON_MAX))).toBeNull();
    expect(validateRejectReason("a".repeat(REASON_MAX + 1))).toBe("sellerOps.errors.reasonTooLong");
  });
});

describe("validateInspectionNote", () => {
  it("treats an empty note as valid", () => {
    expect(validateInspectionNote("")).toBeNull();
  });
});

describe("reject reason presets", () => {
  it("lists the four prototype presets", () => {
    expect(REJECT_PRESET_IDS).toEqual(["wear", "tag", "window", "other"]);
  });

  it("enables reject only once a valid reason is present", () => {
    expect(canSubmitReject("")).toBe(false);
    expect(canSubmitReject("Signs of wear")).toBe(true);
  });
});
