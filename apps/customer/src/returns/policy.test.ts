import { describe, expect, it } from "vitest";
import { canSubmitReturn, isRefundAccountValid, isWithinReturnWindow, lastDeliveredAt, returnErrorKey, returnQtyOptions } from "./policy";

const DAY = 24 * 60 * 60 * 1000;
const DELIVERED = Date.parse("2026-12-01T00:00:00Z");

describe("isWithinReturnWindow", () => {
  it("accepts up to 7 days after delivery, inclusive", () => {
    expect(isWithinReturnWindow(DELIVERED, DELIVERED + 7 * DAY)).toBe(true);
    expect(isWithinReturnWindow(DELIVERED, DELIVERED + 7 * DAY + 1)).toBe(false);
  });
  it("rejects when not delivered or clock is before delivery", () => {
    expect(isWithinReturnWindow(null, DELIVERED)).toBe(false);
    expect(isWithinReturnWindow(DELIVERED, DELIVERED - 1)).toBe(false);
  });
});

describe("isRefundAccountValid", () => {
  const ok = { bankCode: "088", accountNumber: "1101234567890", holderName: "Kim Minsu" };
  it("accepts a well-formed account", () => {
    expect(isRefundAccountValid(ok)).toBe(true);
    expect(isRefundAccountValid({ ...ok, bankCode: "02" })).toBe(true);
  });
  it("rejects bad bank codes, account numbers and holder names", () => {
    expect(isRefundAccountValid({ ...ok, bankCode: "0088" })).toBe(false);
    expect(isRefundAccountValid({ ...ok, accountNumber: "12" })).toBe(false);
    expect(isRefundAccountValid({ ...ok, accountNumber: "1101-2345" })).toBe(false);
    expect(isRefundAccountValid({ ...ok, holderName: "Kim 9" })).toBe(false);
    expect(isRefundAccountValid({ ...ok, holderName: "" })).toBe(false);
  });
});

describe("lastDeliveredAt", () => {
  it("uses the latest delivered waybill and ignores undelivered ones", () => {
    const shipments = [
      { deliveredAt: "2026-12-01T00:00:00Z" },
      { deliveredAt: "2026-12-03T00:00:00Z" },
      { deliveredAt: null },
    ];
    expect(lastDeliveredAt(shipments)).toBe(Date.parse("2026-12-03T00:00:00Z"));
    expect(lastDeliveredAt([{ deliveredAt: null }])).toBeNull();
  });
});

describe("returnQtyOptions", () => {
  it("lists 1..lineQty", () => {
    expect(returnQtyOptions(3)).toEqual([1, 2, 3]);
  });
});

describe("canSubmitReturn", () => {
  it("requires a replacement variant only for exchanges", () => {
    expect(canSubmitReturn("RETURN", undefined)).toBe(true);
    expect(canSubmitReturn("EXCHANGE", undefined)).toBe(false);
    expect(canSubmitReturn("EXCHANGE", "sku-1")).toBe(true);
  });
});

describe("returnErrorKey", () => {
  it("maps known codes and falls back for unknown ones", () => {
    expect(returnErrorKey("RETURN_WINDOW_CLOSED")).toBe("returns.error.RETURN_WINDOW_CLOSED");
    expect(returnErrorKey("SOMETHING_ELSE")).toBe("returns.error.generic");
  });
});
