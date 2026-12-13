import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { canConfirm, canShip, canSoldOut, carrierLabel, isOrderListTab, rejectionReasonKey, shipmentFieldError, shortId, statusForTab, toggleSelection, toShipmentInput, totalQty } from "./orderRules";

const order = (status: string, qty = 1): SellerOrder => ({
  id: `o-${status}`,
  status,
  subtotalKrw: 1000,
  shipment: null,
  items: [{ productTitle: "p", size: "M", color: "black", qty, lineTotalKrw: 1000 }],
});

describe("statusForTab", () => {
  it("maps list tabs to API status filters", () => {
    expect(statusForTab("paid")).toBe("PAID");
    expect(statusForTab("shipped")).toBe("SHIPPED");
    expect(statusForTab("delivered")).toBe("DELIVERED");
  });

  it("falls back to paid for unknown or prototype-key segments", () => {
    expect(statusForTab("nope")).toBe("PAID");
    expect(statusForTab("toString")).toBe("PAID");
    expect(isOrderListTab("invoice")).toBe(false);
  });
});

describe("action gates", () => {
  it("confirms only PAID groups", () => {
    expect(canConfirm(order("PAID"))).toBe(true);
    expect(canConfirm(order("PREPARING"))).toBe(false);
  });

  it("ships and sells out only before shipment", () => {
    expect([canShip(order("PAID")), canShip(order("PREPARING")), canShip(order("SHIPPED"))]).toEqual([true, true, false]);
    expect(canSoldOut(order("PREPARING"))).toBe(true);
    expect(canSoldOut(order("DELIVERED"))).toBe(false);
  });
});

describe("selection and totals", () => {
  it("toggles an id without mutating the previous set", () => {
    const first = toggleSelection(new Set(), "a");
    const second = toggleSelection(first, "a");
    expect([...first]).toEqual(["a"]);
    expect(second.size).toBe(0);
  });

  it("sums quantities across items", () => {
    const o = { ...order("PAID", 2), items: [...order("PAID", 2).items, ...order("PAID", 3).items] };
    expect(totalQty(o)).toBe(5);
  });
});

const CARRIERS = new Set(["cj_logistics", "hanjin"]);

describe("shipment input", () => {
  it("accepts a listed carrier and a plain waybill", () => {
    expect(shipmentFieldError({ carrier: "cj_logistics", tracking: "689312045521" }, CARRIERS)).toBeNull();
  });

  it("flags an unpicked or unlisted carrier before the tracking number", () => {
    expect(shipmentFieldError({ carrier: "", tracking: "1234" }, CARRIERS)).toBe("carrier");
    expect(shipmentFieldError({ carrier: "cj", tracking: "1234" }, CARRIERS)).toBe("carrier");
    expect(shipmentFieldError({ carrier: "hanjin", tracking: "12 34" }, CARRIERS)).toBe("tracking");
  });

  it("sends the picked code as is and trims the waybill", () => {
    expect(toShipmentInput({ carrier: "cj_logistics", tracking: " 689312045521 " })).toEqual({ carrierCode: "cj_logistics", trackingNo: "689312045521" });
  });
});

describe("carrier label", () => {
  const cj = { code: "cj_logistics", labelKo: "CJ대한통운", labelEn: "CJ Logistics" };

  it("follows the seller center language", () => {
    expect(carrierLabel(cj, "ko")).toBe("CJ대한통운");
    expect(carrierLabel(cj, "en")).toBe("CJ Logistics");
  });
});

describe("rejection reason", () => {
  it("maps known server codes to a reason sentence key", () => {
    expect(rejectionReasonKey("CARRIER_UNSUPPORTED")).toBe("invoice.reason.CARRIER_UNSUPPORTED");
    expect(rejectionReasonKey("TRACKING_NO_IN_USE")).toBe("invoice.reason.TRACKING_NO_IN_USE");
    expect(rejectionReasonKey("NETWORK_ERROR")).toBe("invoice.reason.NETWORK_ERROR");
  });

  it("never surfaces an unknown raw code", () => {
    expect(rejectionReasonKey("SOMETHING_NEW")).toBe("invoice.reason.unknown");
    expect(rejectionReasonKey(undefined)).toBe("invoice.reason.unknown");
  });
});

describe("shortId", () => {
  it("uses the distinct tail of UUIDv7 ids, which share a timestamp head", () => {
    expect(shortId("019b0000-0000-7000-8000-00000000abcd")).toBe("0000abcd");
    expect(shortId("019b0000-0000-7000-8000-00000000abcd")).not.toBe(shortId("019b0000-0000-7000-8000-00000000ef01"));
  });
});
