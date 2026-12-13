import { describe, expect, it } from "vitest";
import type { SellerOrder } from "./api";
import { canConfirm, canShip, canSoldOut, carrierLabel, invoiceRowStatus, isOrderListTab, rejectionReasonKey, saveSummary, shipmentFieldError, shortId, statusForTab, toggleSelection, toShipmentInput, totalQty } from "./orderRules";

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
    expect(rejectionReasonKey("TRACKING_NOT_FOUND")).toBe("invoice.reason.TRACKING_NOT_FOUND");
    expect(rejectionReasonKey("TRACKING_LOOKUP_UNAVAILABLE")).toBe("invoice.reason.TRACKING_LOOKUP_UNAVAILABLE");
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

describe("invoice row status", () => {
  const NOW = Date.parse("2026-12-09T09:00:00+09:00");
  const due = (iso: string) => ({ shipDueAt: iso });
  const empty = { carrier: "", tracking: "" };
  const filled = { carrier: "cj_logistics", tracking: "689312045521" };

  it("shows the carrier lookup for the current draft", () => {
    expect(invoiceRowStatus(filled, { ...filled, result: "FOUND" }, due("2026-12-10T18:00:00+09:00"), NOW)).toBe("found");
    expect(invoiceRowStatus(filled, { ...filled, result: "NOT_FOUND" }, due("2026-12-10T18:00:00+09:00"), NOW)).toBe("notFound");
    expect(invoiceRowStatus(filled, { ...filled, result: "UNAVAILABLE" }, due("2026-12-10T18:00:00+09:00"), NOW)).toBe("unavailable");
    expect(invoiceRowStatus(filled, { ...filled, result: "PENDING" }, due("2026-12-10T18:00:00+09:00"), NOW)).toBe("checking");
  });

  it("ignores a lookup made for an older draft and shows typing instead", () => {
    const stale = { carrier: "cj_logistics", tracking: "68931204", result: "FOUND" as const };
    expect(invoiceRowStatus(filled, stale, due("2026-12-20T18:00:00+09:00"), NOW)).toBe("typing");
  });

  it("flags rows without a waybill that are due within a day or overdue", () => {
    expect(invoiceRowStatus(empty, undefined, due("2026-12-10T08:00:00+09:00"), NOW)).toBe("dueSoon");
    expect(invoiceRowStatus(empty, undefined, due("2026-12-09T08:00:00+09:00"), NOW)).toBe("overdue");
    expect(invoiceRowStatus(empty, undefined, due("2026-12-12T18:00:00+09:00"), NOW)).toBeNull();
    expect(invoiceRowStatus(empty, undefined, { shipDueAt: null }, NOW)).toBeNull();
  });
});

describe("invoice save summary", () => {
  it("counts rows that could not be saved and the rest that shipped", () => {
    expect(saveSummary([{ id: "a", ok: true }, { id: "b", ok: false, code: "TRACKING_NOT_FOUND" }, { id: "c", ok: false, code: "TRACKING_NO_IN_USE" }])).toEqual({
      failed: 2,
      shipped: 1,
    });
    expect(saveSummary([])).toEqual({ failed: 0, shipped: 0 });
  });
});
