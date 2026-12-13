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
  exchangeCarrier: null,
  exchangeTrackingNo: null,
  exchangeShippedAt: null,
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
  const shipped = {
    exchangeCarrier: "CJ_LOGISTICS",
    exchangeTrackingNo: "689312047710",
    exchangeShippedAt: "2026-12-06T02:00:00Z",
  };

  it("is null for a return", () => {
    expect(exchangeShipmentOf({ ...base, ...shipped })).toBeNull();
  });

  it("ignores the buyer's return pickup waybill", () => {
    expect(
      exchangeShipmentOf({ ...base, kind: "EXCHANGE", status: "COMPLETED", pickupCarrier: "HANJIN", pickupTrackingNo: "123456" }),
    ).toBeNull();
  });

  it("returns the replacement waybill once the seller shipped it", () => {
    expect(exchangeShipmentOf({ ...base, kind: "EXCHANGE", status: "COMPLETED", ...shipped })).toEqual({
      carrier: "CJ_LOGISTICS",
      trackingNo: "689312047710",
      shippedAt: "2026-12-06T02:00:00Z",
    });
  });
});
