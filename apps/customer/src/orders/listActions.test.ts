import { describe, expect, it } from "vitest";
import { orderRowActions, orderRowStatusKey } from "./listActions";

describe("orderRowActions", () => {
  it("paid before the seller confirms: Cancel and Details", () => {
    expect(orderRowActions({ status: "PAID", preparing: false })).toEqual(["cancel", "details"]);
  });

  it("paid and preparing: Details only (cancel is a request on the detail)", () => {
    expect(orderRowActions({ status: "PAID", preparing: true })).toEqual(["details"]);
  });

  it("shipped: Track and Details", () => {
    expect(orderRowActions({ status: "SHIPPED", preparing: false })).toEqual(["track", "details"]);
  });

  it("delivered: Confirm purchase and Problem with order", () => {
    expect(orderRowActions({ status: "DELIVERED", preparing: false })).toEqual(["confirm", "problem"]);
  });

  it("cancelled or refunded: Refund details", () => {
    expect(orderRowActions({ status: "CANCELLED", preparing: false })).toEqual(["refundDetails"]);
    expect(orderRowActions({ status: "REFUNDED", preparing: false })).toEqual(["refundDetails"]);
  });

  it("anything else: Details", () => {
    expect(orderRowActions({ status: "PURCHASE_CONFIRMED", preparing: false })).toEqual(["details"]);
  });
});

describe("orderRowStatusKey", () => {
  it("shows Preparing for a paid order a seller is packing", () => {
    expect(orderRowStatusKey({ status: "PAID", preparing: true })).toBe("order.filter.PREPARING");
    expect(orderRowStatusKey({ status: "PAID", preparing: false })).toBe("order.status.PAID");
  });
});
