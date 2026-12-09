import { describe, expect, it } from "vitest";
import {
  REASON_MAX, awaitsReturn, canConfirmReturn, canDecide, canInspect, canRegisterPickup, exchangeShipmentProblem,
  validateInspectionNote, validateRejectReason, validateShipment,
} from "./returns";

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

describe("return shipment steps", () => {
  it("registers the return shipment only after approval", () => {
    expect(canRegisterPickup({ status: "APPROVED" })).toBe(true);
    expect(canRegisterPickup({ status: "REQUESTED" })).toBe(false);
  });

  it("enables Confirm return only while the shipment is out", () => {
    expect(canConfirmReturn({ status: "PICKUP_SCHEDULED" })).toBe(true);
    expect(canConfirmReturn({ status: "APPROVED" })).toBe(false);
  });
});

describe("validateShipment", () => {
  it("requires a known courier", () => {
    expect(validateShipment(null, "1234-5678")).toBe("sellerOps.errors.carrierRequired");
    expect(validateShipment("UNKNOWN", "1234-5678")).toBe("sellerOps.errors.carrierRequired");
  });

  it("accepts 4 to 40 letters, digits or dashes", () => {
    expect(validateShipment("HANJIN", "ABCD")).toBeNull();
    expect(validateShipment("HANJIN", "abc")).toBe("sellerOps.errors.trackingInvalid");
    expect(validateShipment("HANJIN", "x".repeat(41))).toBe("sellerOps.errors.trackingInvalid");
    expect(validateShipment("HANJIN", "12 34")).toBe("sellerOps.errors.trackingInvalid");
  });
});

describe("exchangeShipmentProblem", () => {
  it("demands the exchange shipment only for a passed EXCHANGE", () => {
    expect(exchangeShipmentProblem("EXCHANGE", true, null, "")).toBe("sellerOps.errors.exchangeShipmentRequired");
    expect(exchangeShipmentProblem("EXCHANGE", true, "LOGEN", "EX-1234")).toBeNull();
    expect(exchangeShipmentProblem("EXCHANGE", false, null, "")).toBeNull();
    expect(exchangeShipmentProblem("RETURN", true, null, "")).toBeNull();
  });
});
