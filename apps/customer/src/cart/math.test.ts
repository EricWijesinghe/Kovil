import { describe, expect, it } from "vitest";
import { addLine, cartCount, cartTotal, clampQty, groupBySeller, isSoldOut, purchasableSubtotal, setQty, shippingFee, type CartLine } from "./math";

const base = { productId: "p1", variantId: "M-black", title: "Linen shirt", variantLabel: "M / Black", unitKrw: 25000, stock: 3 };

describe("cart math", () => {
  it("merges the same variant and clamps to stock", () => {
    const once = addLine([], base);
    const twice = addLine(once, { ...base, qty: 5 });
    expect(twice).toHaveLength(1);
    expect(twice[0]?.qty).toBe(3);
  });

  it("keeps different variants on separate lines", () => {
    const lines = addLine(addLine([], base), { ...base, variantId: "L-black", stock: 9 });
    expect(lines).toHaveLength(2);
  });

  it("removes a line when qty drops to zero and totals in KRW", () => {
    const lines: CartLine[] = addLine([], { ...base, stock: 9, qty: 2 });
    expect(cartTotal(lines)).toBe(50000);
    expect(cartCount(lines)).toBe(2);
    expect(setQty(lines, lines[0]!.key, 0)).toEqual([]);
  });

  it("clamps quantities to the per-order maximum", () => {
    expect(clampQty(99, 100)).toBe(10);
    expect(clampQty(-2, 5)).toBe(0);
  });

  it("charges shipping below the free threshold only", () => {
    expect(shippingFee(0)).toBe(0);
    expect(shippingFee(49_999)).toBe(3000);
    expect(shippingFee(50_000)).toBe(0);
  });
});

const line = (over: Partial<CartLine>): CartLine => ({ ...base, key: `p1:${over.variantId ?? "M-black"}`, qty: 1, ...over });

describe("sold-out lines", () => {
  it("are unchecked: excluded from the subtotal", () => {
    const lines = [line({ unitKrw: 10_000, qty: 2 }), line({ variantId: "L", unitKrw: 99_000, stock: 0 })];
    expect(isSoldOut(lines[1]!)).toBe(true);
    expect(purchasableSubtotal(lines)).toBe(20_000);
  });
});

describe("groupBySeller", () => {
  it("splits shipping and free-shipping progress per seller", () => {
    const groups = groupBySeller([
      line({ sellerId: "a", unitKrw: 60_000 }),
      line({ sellerId: "b", variantId: "x", unitKrw: 8_950 }),
      line({ sellerId: "b", variantId: "y", unitKrw: 32_000, qty: 1 }),
    ]);
    expect(groups.map((g) => g.sellerId)).toEqual(["a", "b"]);
    expect(groups[0]).toMatchObject({ subtotal: 60_000, shipping: 0, remainingForFree: 0, progressPct: 100 });
    expect(groups[1]).toMatchObject({ subtotal: 40_950, shipping: 3_000, remainingForFree: 9_050, progressPct: 82 });
  });

  it("charges shipping per group under the threshold", () => {
    const [group] = groupBySeller([line({ sellerId: "b", unitKrw: 20_000, qty: 2 })]);
    expect(group).toMatchObject({ subtotal: 40_000, shipping: 3_000, remainingForFree: 10_000, progressPct: 80 });
  });

  it("returns no groups for an empty cart and a sold-out-only group charges nothing", () => {
    expect(groupBySeller([])).toEqual([]);
    const [group] = groupBySeller([line({ sellerId: "c", stock: 0 })]);
    expect(group).toMatchObject({ subtotal: 0, shipping: 0, progressPct: 0 });
  });
});
