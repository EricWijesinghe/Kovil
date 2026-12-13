import { describe, expect, it } from "vitest";
import { cancelReasonKey, canRejectCancel, rejectTrackingValid, SOLD_OUT_REASONS, soldOutRateLine } from "./cancelRules";

describe("sold-out reasons", () => {
  it("lists exactly the four codes the server accepts, stock first", () => {
    expect(SOLD_OUT_REASONS).toEqual(["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"]);
  });

  it("formats the current rate against the limit", () => {
    expect(soldOutRateLine({ soldOutRatePercent: 3.1, soldOutLimitPercent: 10 })).toEqual({ rate: "3.1", limit: "10" });
    expect(soldOutRateLine({ soldOutRatePercent: 0, soldOutLimitPercent: 10 })).toEqual({ rate: "0.0", limit: "10" });
    expect(soldOutRateLine(undefined)).toBeNull();
  });
});

describe("cancel request rules", () => {
  it("maps known buyer reasons to their key and unknown ones to other", () => {
    expect(cancelReasonKey("CHANGE_OF_MIND")).toBe("cancels.reason.CHANGE_OF_MIND");
    expect(cancelReasonKey("BUYER_CANCELLED")).toBe("cancels.reason.BUYER_CANCELLED");
    expect(cancelReasonKey("SOMETHING_NEW")).toBe("cancels.reason.OTHER");
  });

  it("allows reject only after shipment", () => {
    expect(canRejectCancel({ shipped: true })).toBe(true);
    expect(canRejectCancel({ shipped: false })).toBe(false);
  });

  it("requires a plausible tracking number to reject", () => {
    expect(rejectTrackingValid(" 689312045521 ")).toBe(true);
    expect(rejectTrackingValid("")).toBe(false);
    expect(rejectTrackingValid("12")).toBe(false);
    expect(rejectTrackingValid("6893 1204")).toBe(false);
  });
});
