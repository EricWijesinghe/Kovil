import { describe, expect, it } from "vitest";
import { freeShipProgress, groupCart, liveLines, pruneSelection, shippingDisplay, toggleSelectAll } from "./selection";
import type { CartLine } from "./math";

const line = (key: string, soldOut = false): CartLine => ({
  key, productId: "p", variantId: key, title: key, variantLabel: "M", unitKrw: 1000, qty: 1, stock: 3, soldOut,
});
const lines = [line("a"), line("b", true), line("c")];

describe("cart selection", () => {
  it("keeps only buyable lines", () => {
    expect(liveLines(lines).map((l) => l.key)).toEqual(["a", "c"]);
  });

  it("drops sold-out and missing keys from the selection", () => {
    expect(pruneSelection(["a", "b", "gone"], lines)).toEqual(["a"]);
  });

  it("selects every live line, then clears", () => {
    expect(toggleSelectAll([], lines)).toEqual(["a", "c"]);
    expect(toggleSelectAll(["a", "c"], lines)).toEqual([]);
    expect(toggleSelectAll(["a"], lines)).toEqual(["a", "c"]);
  });

  it("selects nothing when every line is sold out", () => {
    expect(toggleSelectAll([], [line("b", true)])).toEqual([]);
  });
});

describe("freeShipProgress", () => {
  it("reports the share of the threshold, capped at 100", () => {
    expect(freeShipProgress(45000, 50000)).toBe(90);
    expect(freeShipProgress(80000, 50000)).toBe(100);
    expect(freeShipProgress(0, 0)).toBe(100);
  });
});

describe("groupCart", () => {
  const lines = [line("p1:a"), line("p2:b")];
  it("puts each seller's lines under its own group and subtotal", () => {
    const sellers = [
      { sellerId: "s1", identity: { name: "MIXXO" }, subtotalKrw: 1000, shippingKrw: 3000, items: [{ productId: "p1", skuId: "a" }] },
      { sellerId: "s2", identity: { name: "dear.min" }, subtotalKrw: 1000, shippingKrw: 0, items: [{ productId: "p2", skuId: "b" }] },
    ];
    const groups = groupCart(lines, sellers);
    expect(groups.map((g) => [g.id, g.name, g.lines.map((l) => l.key)])).toEqual([
      ["s1", "MIXXO", ["p1:a"]],
      ["s2", "dear.min", ["p2:b"]],
    ]);
  });

  it("uses one flat group when the server sent no sellers", () => {
    const [only] = groupCart(lines, []);
    expect(only?.lines).toHaveLength(2);
    expect(only?.subtotalKrw).toBe(2000);
  });
});

describe("shippingDisplay", () => {
  it("shows free shipping when the server quotes zero", () => {
    expect(shippingDisplay(60_000, 0, 50_000)).toEqual({ kind: "free" });
  });

  it("shows the fee, the gap to free shipping and its progress", () => {
    expect(shippingDisplay(20_000, 3_000, 50_000)).toEqual({ kind: "fee", feeKrw: 3_000, moreForFreeKrw: 30_000, progress: 40 });
  });

  it("shows the fee alone when the seller offers no free-shipping threshold", () => {
    expect(shippingDisplay(20_000, 3_000, null)).toEqual({ kind: "fee", feeKrw: 3_000 });
  });
});
