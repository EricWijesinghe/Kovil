import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { canApproveCancelRequest, canMarkSoldOut, canRejectCancelRequest, trackingMatches } from "./orderActions";

const order = (over: Partial<SellerOrder>): SellerOrder => ({
  id: "o1",
  status: "PAID",
  subtotalKrw: 1000,
  items: [],
  shipment: null,
  cancelRequest: null,
  ...over,
});

describe("web seller order actions", () => {
  it("sold-out is open before shipment only", () => {
    expect(canMarkSoldOut(order({ status: "PAID" }))).toBe(true);
    expect(canMarkSoldOut(order({ status: "SHIPPED" }))).toBe(false);
  });

  it("approve before shipment, reject after shipment, both only while pending", () => {
    expect(canApproveCancelRequest(order({ status: "PREPARING", cancelRequest: "PENDING" }))).toBe(true);
    expect(canApproveCancelRequest(order({ status: "SHIPPED", cancelRequest: "PENDING" }))).toBe(false);
    expect(canRejectCancelRequest(order({ status: "SHIPPED", cancelRequest: "PENDING" }))).toBe(true);
    expect(canRejectCancelRequest(order({ status: "PREPARING", cancelRequest: "PENDING" }))).toBe(false);
  });

  it("matches the typed tracking number to the one on record", () => {
    const shipped = order({
      status: "SHIPPED",
      shipment: { carrierCode: "cj", trackingNo: "689312045521", shippedAt: "2026-12-09T00:00:00Z" },
    });
    expect(trackingMatches(" 689312045521 ", shipped)).toBe(true);
    expect(trackingMatches("000", shipped)).toBe(false);
  });
});
