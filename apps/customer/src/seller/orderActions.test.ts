import { describe, expect, it } from "vitest";
import type { SellerOrder } from "../api/commerceTypes";
import {
  DEFAULT_SOLD_OUT_REASON,
  SOLD_OUT_REASONS,
  canApproveCancelRequest,
  canMarkSoldOut,
  canRejectCancelRequest,
  trackingMatches,
} from "./orderActions";

const order = (over: Partial<SellerOrder>): SellerOrder =>
  ({ id: "o1", status: "PAID", subtotalKrw: 1000, items: [], shipment: null, cancelRequest: null, ...over }) as SellerOrder;

describe("sold-out cancel", () => {
  it("offers the four picker reasons with OUT_OF_STOCK as default", () => {
    expect(SOLD_OUT_REASONS).toEqual(["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"]);
    expect(DEFAULT_SOLD_OUT_REASON).toBe("OUT_OF_STOCK");
  });

  it("is open only before shipment", () => {
    expect(canMarkSoldOut(order({ status: "PAID" }))).toBe(true);
    expect(canMarkSoldOut(order({ status: "PREPARING" }))).toBe(true);
    expect(canMarkSoldOut(order({ status: "SHIPPED" }))).toBe(false);
  });
});

describe("buyer cancel request", () => {
  it("approve is allowed while pending and not shipped", () => {
    expect(canApproveCancelRequest(order({ status: "PREPARING", cancelRequest: "PENDING" }))).toBe(true);
    expect(canApproveCancelRequest(order({ status: "PREPARING", cancelRequest: null }))).toBe(false);
    expect(canApproveCancelRequest(order({ status: "SHIPPED", cancelRequest: "PENDING" }))).toBe(false);
  });

  it("reject is allowed only after shipment while pending", () => {
    expect(canRejectCancelRequest(order({ status: "SHIPPED", cancelRequest: "PENDING" }))).toBe(true);
    expect(canRejectCancelRequest(order({ status: "PREPARING", cancelRequest: "PENDING" }))).toBe(false);
  });

  it("reject needs the tracking number on record", () => {
    const shipped = order({
      status: "SHIPPED",
      shipment: { carrierCode: "cj_logistics", trackingNo: "689312045521", shippedAt: "2026-12-09T00:00:00Z" },
    });
    expect(trackingMatches(" 689312045521 ", shipped)).toBe(true);
    expect(trackingMatches("", shipped)).toBe(false);
    expect(trackingMatches("000000", shipped)).toBe(false);
    expect(trackingMatches("689312045521", order({ shipment: null }))).toBe(false);
  });
});
