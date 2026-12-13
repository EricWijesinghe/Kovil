import { describe, expect, it } from "vitest";
import { ApiError } from "../api/client";
import { EXCHANGE_CARRIERS, canShipExchange, exchangeErrorKey, validateExchangeShipment } from "./exchangeShipment";

const passed = { kind: "EXCHANGE", status: "COMPLETED", replacementLineId: "l2", exchangeShippedAt: null } as const;

describe("canShipExchange", () => {
  it("opens the form for a passed exchange that has not shipped", () => {
    expect(canShipExchange(passed)).toBe(true);
  });

  it("stays closed for a return, before inspection passes, after a failed inspection or once shipped", () => {
    expect(canShipExchange({ ...passed, kind: "RETURN" })).toBe(false);
    expect(canShipExchange({ ...passed, status: "RECEIVED" })).toBe(false);
    expect(canShipExchange({ ...passed, status: "INSPECTION_FAILED" })).toBe(false);
    expect(canShipExchange({ ...passed, replacementLineId: null })).toBe(false);
    expect(canShipExchange({ ...passed, exchangeShippedAt: "2026-12-06T02:00:00Z" })).toBe(false);
  });
});

describe("validateExchangeShipment", () => {
  it("accepts a listed carrier and a 4 to 40 character tracking number", () => {
    expect(validateExchangeShipment({ carrierCode: "CJ_LOGISTICS", trackingNo: " 6893-1204-7710 " })).toEqual({});
  });

  it("requires a carrier from the list, never free text", () => {
    expect(validateExchangeShipment({ carrierCode: "", trackingNo: "689312047710" }).carrierCode).toBe("sellerExchange.carrierRequired");
    expect(validateExchangeShipment({ carrierCode: "cj", trackingNo: "689312047710" }).carrierCode).toBe("sellerExchange.carrierRequired");
  });

  it("rejects short or malformed tracking numbers", () => {
    expect(validateExchangeShipment({ carrierCode: "HANJIN", trackingNo: "123" }).trackingNo).toBe("sellerExchange.trackingInvalid");
    expect(validateExchangeShipment({ carrierCode: "HANJIN", trackingNo: "12 34 56" }).trackingNo).toBe("sellerExchange.trackingInvalid");
  });

  it("lists the server CarrierCode enum", () => {
    expect(EXCHANGE_CARRIERS).toEqual(["CJ_LOGISTICS", "HANJIN", "LOTTE", "EPOST", "LOGEN", "KDEXP", "DAESIN", "ILYANG"]);
  });
});

describe("exchangeErrorKey", () => {
  it("names a reused waybill and falls back to the generic failure", () => {
    expect(exchangeErrorKey(new ApiError(409, "WAYBILL_IN_USE"))).toBe("sellerExchange.waybillInUse");
    expect(exchangeErrorKey(new ApiError(409, "ILLEGAL_TRANSITION"))).toBe("sellerOps.errors.actionFailed");
    expect(exchangeErrorKey(new Error("offline"))).toBe("sellerOps.errors.actionFailed");
  });
});
