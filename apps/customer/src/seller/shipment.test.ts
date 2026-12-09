import { describe, expect, it } from "vitest";
import { canMarkPreparing, canMarkShipped, canMarkSoldOut, validateShipment } from "./shipment";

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
});

describe("sold-out eligibility", () => {
  it("allows a sold-out cancel only before the item ships", () => {
    expect(canMarkSoldOut({ status: "PAID" })).toBe(true);
    expect(canMarkSoldOut({ status: "PREPARING" })).toBe(true);
    expect(canMarkSoldOut({ status: "SHIPPED" })).toBe(false);
  });
});
