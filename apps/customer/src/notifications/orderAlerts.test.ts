import { describe, expect, it } from "vitest";
import { isFirstOrder } from "./firstOrder";

describe("isFirstOrder", () => {
  it("is true for a single order with no further page", () => {
    expect(isFirstOrder({ items: [{ id: "a" }], nextCursor: null })).toBe(true);
  });
  it("is false when the member already had an earlier order", () => {
    expect(isFirstOrder({ items: [{ id: "a" }, { id: "b" }], nextCursor: null })).toBe(false);
  });
  it("is false when more pages exist", () => {
    expect(isFirstOrder({ items: [{ id: "a" }], nextCursor: "next" })).toBe(false);
  });
  it("is false for an empty list", () => {
    expect(isFirstOrder({ items: [], nextCursor: null })).toBe(false);
  });
});
