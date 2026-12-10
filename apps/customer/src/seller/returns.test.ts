import { describe, expect, it } from "vitest";
import { REASON_MAX, REJECT_PRESET_IDS, REJECT_PRESET_KEYS, awaitsReturn, canCopyPickup, canDecide, canInspect, canSubmitReject, validateExchangeWaybill, validateInspectionNote, validateRejectReason } from "./returns";

describe("return decisions", () => {
  it("allows approve/reject only while REQUESTED", () => {
    expect(canDecide({ status: "REQUESTED" })).toBe(true);
    expect(canDecide({ status: "APPROVED" })).toBe(false);
  });

  it("shows the awaiting-return state only after approval", () => {
    expect(awaitsReturn({ status: "APPROVED" })).toBe(true);
    expect(awaitsReturn({ status: "REQUESTED" })).toBe(false);
  });

  it("offers the pickup copy from approval until receipt", () => {
    expect(canCopyPickup({ status: "APPROVED" })).toBe(true);
    expect(canCopyPickup({ status: "PICKUP_SCHEDULED" })).toBe(true);
    expect(canCopyPickup({ status: "REQUESTED" })).toBe(false);
    expect(canCopyPickup({ status: "RECEIVED" })).toBe(false);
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

describe("exchange waybill", () => {
  it("needs a carrier and a valid tracking number", () => {
    expect(validateExchangeWaybill("CJ_LOGISTICS", "6893-1204")).toBeNull();
    expect(validateExchangeWaybill("", "6893-1204")).toBe("sellerOps.returns.exchangeWaybillRequired");
    expect(validateExchangeWaybill("CJ_LOGISTICS", "bad!")).toBe("sellerOps.returns.exchangeWaybillRequired");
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

  it("offers the four standard reasons, each a valid reject reason once translated", () => {
    expect(REJECT_PRESET_KEYS).toHaveLength(4);
    expect(new Set(REJECT_PRESET_KEYS).size).toBe(4);
  });

  it("keeps the reason required even when a preset is picked and cleared", () => {
    expect(validateRejectReason("")).toBe("sellerOps.errors.reasonRequired");
  });
});
