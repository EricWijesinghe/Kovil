import { describe, expect, it } from "vitest";
import type { ReturnView } from "../api/returns";
import { exchangeShipmentOf, returnTermsOf } from "./approvedTerms";

const base: ReturnView = {
  id: "r1",
  orderId: "o1",
  sellerOrderId: "so1",
  orderLineId: "l1",
  kind: "RETURN",
  reasonCode: "CHANGED_MIND",
  qty: 1,
  status: "APPROVED",
  refundAmountKrw: null,
  replacementLineId: null,
  pickupCarrier: null,
  pickupTrackingNo: null,
  requestedAt: "2026-12-01T00:00:00Z",
  sellerId: 7,
  rejectReason: null,
  helpRequestedAt: null,
  helpEscalationDueAt: null,
  returnAddress: null,
  returnFeeKrw: null,
};

describe("returnTermsOf", () => {
  it("is null before the seller approves", () => {
    expect(returnTermsOf(base)).toBeNull();
  });

  it("is null for a blank address", () => {
    expect(returnTermsOf({ ...base, returnAddress: "   " })).toBeNull();
  });

  it("returns the snapshot address and fee", () => {
    expect(returnTermsOf({ ...base, returnAddress: "서울 중구 1", returnFeeKrw: 2500 })).toEqual({
      address: "서울 중구 1",
      feeKrw: 2500,
    });
  });

  it("treats a missing fee as zero", () => {
    expect(returnTermsOf({ ...base, returnAddress: "서울 중구 1" })?.feeKrw).toBe(0);
  });
});

describe("exchangeShipmentOf", () => {
  it("is null for a return even with tracking", () => {
    expect(exchangeShipmentOf({ ...base, pickupCarrier: "CJ", pickupTrackingNo: "123" })).toBeNull();
  });

  it("is null for an exchange without tracking", () => {
    expect(exchangeShipmentOf({ ...base, kind: "EXCHANGE", pickupCarrier: "CJ" })).toBeNull();
  });

  it("returns carrier and tracking for a shipped exchange", () => {
    expect(
      exchangeShipmentOf({ ...base, kind: "EXCHANGE", pickupCarrier: "CJ", pickupTrackingNo: "123" }),
    ).toEqual({ carrier: "CJ", trackingNo: "123" });
  });
});
