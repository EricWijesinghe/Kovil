import { describe, expect, it } from "vitest";
import { inlineStockVariant, MAX_STOCK, parseKrwInput, parseStockInput, saleToggle } from "./quickEdit";

describe("parseKrwInput", () => {
  it("accepts a positive whole amount and trims spaces", () => {
    expect(parseKrwInput(" 64400 ")).toBe(64_400);
  });

  it.each(["", "0", "-5", "12.5", "1e3", "abc"])("rejects %j", (text) => {
    expect(parseKrwInput(text)).toBeNull();
  });
});

describe("parseStockInput", () => {
  it("accepts zero for sold out and the server maximum", () => {
    expect(parseStockInput("0")).toBe(0);
    expect(parseStockInput(String(MAX_STOCK))).toBe(MAX_STOCK);
  });

  it.each(["-1", "1.5", String(MAX_STOCK + 1), ""])("rejects %j", (text) => {
    expect(parseStockInput(text)).toBeNull();
  });
});

describe("inlineStockVariant", () => {
  it("returns the only option of a single-option product", () => {
    expect(inlineStockVariant([{ id: "v1", stock: 3 }])).toEqual({ id: "v1", stock: 3 });
  });

  it("returns null for a multi-option product so the options screen edits it", () => {
    expect(inlineStockVariant([{ id: "v1", stock: 3 }, { id: "v2", stock: 0 }])).toBeNull();
  });

  it("returns null when the product has no options", () => {
    expect(inlineStockVariant([])).toBeNull();
  });
});

describe("saleToggle", () => {
  it("stops a live product and resumes a paused one", () => {
    expect(saleToggle("LIVE")).toBe("stop");
    expect(saleToggle("PAUSED")).toBe("resume");
  });

  it("offers nothing for products that are not on sale", () => {
    expect(saleToggle("DRAFT")).toBeNull();
    expect(saleToggle("TAKEN_DOWN")).toBeNull();
  });
});
