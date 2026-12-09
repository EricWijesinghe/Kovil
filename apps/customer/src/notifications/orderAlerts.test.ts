import { describe, expect, it } from "vitest";
import { isFirstOrder, shouldOfferOrderAlerts } from "./orderAlerts";

const page = (count: number, nextCursor: string | null = null) => ({
  items: Array.from({ length: count }, (_, i) => ({ id: String(i) })),
  nextCursor,
});

describe("first order detection", () => {
  it("is true for a single order with no further page", () => {
    expect(isFirstOrder(page(1))).toBe(true);
  });

  it("is false with no orders yet", () => {
    expect(isFirstOrder(page(0))).toBe(false);
  });

  it("is false when more orders exist", () => {
    expect(isFirstOrder(page(2))).toBe(false);
    expect(isFirstOrder(page(1, "next"))).toBe(false);
  });
});

describe("order alert offer", () => {
  it("offers after the first order while permission is not granted", () => {
    expect(shouldOfferOrderAlerts(true, "undetermined")).toBe(true);
    expect(shouldOfferOrderAlerts(true, "denied")).toBe(true);
  });

  it("never offers after a later order or when already granted", () => {
    expect(shouldOfferOrderAlerts(false, "undetermined")).toBe(false);
    expect(shouldOfferOrderAlerts(true, "granted")).toBe(false);
  });
});
