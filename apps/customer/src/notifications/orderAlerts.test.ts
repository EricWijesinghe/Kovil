import { describe, expect, it } from "vitest";
import { isFirstOrder, shouldOfferOrderAlerts } from "./orderAlerts";

const order = (id: string, status: string) => ({ id, status });
const page = (items: { id: string; status: string }[], nextCursor: string | null = null) => ({ items, nextCursor });

describe("first order detection (c-push-permission: first order only)", () => {
  it("is true when the just-placed order is the member's only placed order", () => {
    expect(isFirstOrder(page([order("o1", "PAID")]), "o1")).toBe(true);
  });

  it("ignores orders that never got paid", () => {
    expect(isFirstOrder(page([order("o1", "PAID"), order("o0", "CREATED"), order("x", "FAILED")]), "o1")).toBe(true);
  });

  it("is false when another placed order exists or more pages follow", () => {
    expect(isFirstOrder(page([order("o1", "PAID"), order("o0", "REFUNDED")]), "o1")).toBe(false);
    expect(isFirstOrder(page([order("o1", "PAID")], "next"), "o1")).toBe(false);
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
