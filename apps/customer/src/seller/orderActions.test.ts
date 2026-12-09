import { describe, expect, it } from "vitest";
import { DEFAULT_SOLD_OUT_REASON, SOLD_OUT_REASONS, buyerCancelReasonKey, canDecideCancelRequest, canSoldOut } from "./orderActions";

const request = { id: "r1", reasonCode: "CHANGED_MIND", status: "PENDING", requestedAt: "2026-12-09T10:12:00Z" } as const;

describe("sold-out reasons", () => {
  it("offers the four fixed reasons with stock shortage preselected", () => {
    expect(SOLD_OUT_REASONS).toEqual(["STOCK_SHORTAGE", "RESTOCK_DELAY", "DEFECTIVE", "OTHER"]);
    expect(DEFAULT_SOLD_OUT_REASON).toBe("STOCK_SHORTAGE");
  });

  it("allows sold-out cancel only before shipment", () => {
    expect(canSoldOut({ status: "PAID" })).toBe(true);
    expect(canSoldOut({ status: "PREPARING" })).toBe(true);
    expect(canSoldOut({ status: "SHIPPED" })).toBe(false);
    expect(canSoldOut({ status: "CANCELLED" })).toBe(false);
  });
});

describe("buyer cancel request", () => {
  it("is decided only while preparing and pending", () => {
    expect(canDecideCancelRequest({ status: "PREPARING", cancelRequest: request })).toBe(true);
    expect(canDecideCancelRequest({ status: "PREPARING", cancelRequest: null })).toBe(false);
    expect(canDecideCancelRequest({ status: "PAID", cancelRequest: request })).toBe(false);
    expect(canDecideCancelRequest({ status: "PREPARING", cancelRequest: { ...request, status: "REJECTED" } })).toBe(false);
  });

  it("maps known buyer reasons and reads anything else as other", () => {
    expect(buyerCancelReasonKey("CHANGED_MIND")).toBe("sellerAction.cancelRequest.reasons.CHANGED_MIND");
    expect(buyerCancelReasonKey("WHATEVER")).toBe("sellerAction.cancelRequest.reasons.BUYER_CANCELLED");
  });
});
