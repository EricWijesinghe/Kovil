import { describe, expect, it } from "vitest";
import { canMarkItemShipped, canMarkPreparing, canMarkShipped, deadlineState, SHIP_WARN_MS, validateShipment } from "./shipment";

describe("validateShipment", () => {
  it("accepts a registry carrier code and alphanumeric tracking", () => {
    expect(validateShipment({ carrierCode: "cj_logistics", trackingNo: "1234-5678" })).toEqual({});
  });

  it("flags bad carrier and tracking", () => {
    expect(validateShipment({ carrierCode: "CJ", trackingNo: "12" })).toEqual({
      carrierCode: "order.errorCarrier",
      trackingNo: "order.errorTracking",
    });
  });

  it("only allows preparing from PAID and shipping from PAID or PREPARING", () => {
    expect(canMarkPreparing({ status: "PAID" })).toBe(true);
    expect(canMarkPreparing({ status: "PREPARING" })).toBe(false);
    expect(canMarkShipped({ status: "PREPARING" })).toBe(true);
    expect(canMarkShipped({ status: "SHIPPED" })).toBe(false);
  });

  it("ships an item alone only while the group is PREPARING and the item has no waybill", () => {
    const open = { shipment: null };
    const shipped = { shipment: { carrierCode: "CJ", trackingNo: "1", shippedAt: "2026-12-10T00:00:00Z" } };
    expect(canMarkItemShipped({ status: "PREPARING" }, open)).toBe(true);
    expect(canMarkItemShipped({ status: "PREPARING" }, shipped)).toBe(false);
    expect(canMarkItemShipped({ status: "PAID" }, open)).toBe(false);
  });
});

describe("deadlineState", () => {
  const due = Date.parse("2026-12-09T00:00:00Z");
  const iso = new Date(due).toISOString();

  it("is null without a deadline or a parseable date", () => {
    expect(deadlineState(null, due)).toBeNull();
    expect(deadlineState(undefined, due)).toBeNull();
    expect(deadlineState("not-a-date", due)).toBeNull();
  });

  it("stays quiet until one day before the deadline", () => {
    expect(deadlineState(iso, due - SHIP_WARN_MS - 1)).toBeNull();
  });

  it("warns from one day before until the deadline", () => {
    expect(deadlineState(iso, due - SHIP_WARN_MS)).toBe("soon");
    expect(deadlineState(iso, due - 1)).toBe("soon");
  });

  it("is overdue at and after the deadline", () => {
    expect(deadlineState(iso, due)).toBe("overdue");
    expect(deadlineState(iso, due + 3_600_000)).toBe("overdue");
  });
});
