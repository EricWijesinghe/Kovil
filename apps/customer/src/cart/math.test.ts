import { describe, expect, it } from "vitest";
import { addLine, cartCount, cartTotal, clampQty, setQty, shippingFee, swapVariant, type CartLine } from "./math";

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

  it("moves the quantity to another variant, clamped to that variant's stock (C-29)", () => {
    const lines = addLine([], { ...base, qty: 2 });
    const next = { ...base, variantId: "L-black", variantLabel: "L / Black", stock: 1 };
    const swapped = swapVariant(lines, lines[0]?.key ?? "", next);
    expect(swapped).toHaveLength(1);
    expect(swapped[0]).toMatchObject({ variantId: "L-black", qty: 1, stock: 1 });
  });

  it("keeps the cart unchanged when the line to swap is missing", () => {
    const lines = addLine([], base);
    expect(swapVariant(lines, "missing", base)).toEqual(lines);
  });
});
