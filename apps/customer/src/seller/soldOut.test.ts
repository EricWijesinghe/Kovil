import { describe, expect, it } from "vitest";
import { RESTOCK_COUNT, isSoldOut, stockForToggle } from "./soldOut";

describe("per-option sold out", () => {
  it("treats zero or negative stock as sold out", () => {
    expect(isSoldOut(0)).toBe(true);
    expect(isSoldOut(3)).toBe(false);
  });

  it("maps the toggle to stock 0 for sold out and a restock count for on sale", () => {
    expect(stockForToggle(true)).toBe(0);
    expect(stockForToggle(false)).toBe(RESTOCK_COUNT);
    expect(isSoldOut(stockForToggle(false))).toBe(false);
  });
});
