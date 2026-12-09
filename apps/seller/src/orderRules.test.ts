import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { canConfirm, canShip, canSoldOut, isOrderListTab, shipmentFieldError, shortId, statusForTab, toggleSelection, toShipmentInput, totalQty } from "./orderRules";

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

describe("shipment input", () => {
  it("accepts a lowercase carrier and a plain waybill", () => {
    expect(shipmentFieldError({ carrier: "cj", tracking: "689312045521" })).toBeNull();
  });

  it("flags carrier and tracking separately", () => {
    expect(shipmentFieldError({ carrier: "c", tracking: "1234" })).toBe("carrier");
    expect(shipmentFieldError({ carrier: "cj", tracking: "12 34" })).toBe("tracking");
  });

  it("lowercases and trims the carrier before sending", () => {
    expect(toShipmentInput({ carrier: " CJ ", tracking: " 689312045521 " })).toEqual({ carrierCode: "cj", trackingNo: "689312045521" });
  });
});

describe("shortId", () => {
  it("uses the distinct tail of UUIDv7 ids, which share a timestamp head", () => {
    expect(shortId("019b0000-0000-7000-8000-00000000abcd")).toBe("000abcd".slice(-8));
    expect(shortId("019b0000-0000-7000-8000-00000000abcd")).not.toBe(shortId("019b0000-0000-7000-8000-00000000ef01"));
  });
});
