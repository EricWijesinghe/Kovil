import { describe, expect, it } from "vitest";
import { canSoldOut, isSoldOutOverLimit, SOLD_OUT_REASONS, soldOutReasonKey, validateRejectProof, validateSoldOutReason } from "./soldOutCancel";

describe("validateSoldOutReason", () => {
  it("requires one of the four reasons", () => {
    expect(validateSoldOutReason(null)).toBe("sellerOps.soldOut.errorReason");
    expect(validateSoldOutReason("OUT_OF_STOCK")).toBeNull();
    expect(validateSoldOutReason("DEFECT_FOUND")).toBeNull();
  });

  it("offers exactly the four reason keys in prototype order", () => {
    expect(SOLD_OUT_REASONS).toEqual(["OUT_OF_STOCK", "RESTOCK_DELAYED", "DEFECT_FOUND", "OTHER"]);
    expect(soldOutReasonKey("RESTOCK_DELAYED")).toBe("sellerOps.soldOut.reason.RESTOCK_DELAYED");
  });
});

describe("canSoldOut", () => {
  it("allows PAID and PREPARING only", () => {
    expect(canSoldOut("PAID")).toBe(true);
    expect(canSoldOut("PREPARING")).toBe(true);
    expect(canSoldOut("SHIPPED")).toBe(false);
    expect(canSoldOut("CANCELLED")).toBe(false);
  });
});

describe("isSoldOutOverLimit", () => {
  it("warns only strictly above the warning line", () => {
    expect(isSoldOutOverLimit({ percent: 3.1, warningPercent: 5 })).toBe(false);
    expect(isSoldOutOverLimit({ percent: 5, warningPercent: 5 })).toBe(false);
    expect(isSoldOutOverLimit({ percent: 5.1, warningPercent: 5 })).toBe(true);
  });
});

describe("validateRejectProof", () => {
  it("rejects a missing carrier or tracking number", () => {
    expect(validateRejectProof({ carrierCode: "", trackingNo: "" })).toEqual({
      carrierCode: "order.errorCarrier",
      trackingNo: "order.errorTracking",
    });
  });

  it("accepts a valid carrier and tracking number", () => {
    expect(validateRejectProof({ carrierCode: "cj_logistics", trackingNo: "689312045521" })).toEqual({});
  });
});
