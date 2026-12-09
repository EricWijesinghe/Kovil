import { describe, expect, it } from "vitest";
import { toCartLines, toMergeItems } from "./serverCart";
import type { Cart } from "../api/commerceTypes";

const cart: Cart = {
  currency: "KRW",
  itemCount: 3,
  totalKrw: 50000,
  sellers: [
    {
      sellerId: "s1",
      identity: { name: "A", representative: "B", mailOrderNo: "C", businessNo: "***", contact: "x", address: "Seoul" },
      subtotalKrw: 50000,
      shippingKrw: 0,
      freeShippingMinKrw: 50000,
      items: [
        {
          skuId: "sku-1", productId: "p1", productTitle: "Linen shirt", size: "M", color: "Black", qty: 2,
          unitPriceKrw: 25000, lineTotalKrw: 50000, available: true, availableStock: 5,
        },
      ],
    },
  ],
};

describe("server cart mapping", () => {
  it("maps sku to variantId and keeps KRW integers", () => {
    const [line] = toCartLines(cart);
    expect(line).toEqual({
      key: "p1:sku-1", productId: "p1", variantId: "sku-1", title: "Linen shirt",
      variantLabel: "M / Black", unitKrw: 25000, qty: 2, stock: 5, soldOut: false,
    });
  });

  it("returns no lines for an empty cart", () => {
    expect(toCartLines({ ...cart, sellers: [] })).toEqual([]);
  });
});

describe("toMergeItems", () => {
  it("maps guest lines to skuId and qty", () => {
    const lines = [{ key: "p1:sku-1", productId: "p1", variantId: "sku-1", title: "t", variantLabel: "M / Black", unitKrw: 1, qty: 2, stock: 5 }];
    expect(toMergeItems(lines)).toEqual([{ skuId: "sku-1", qty: 2 }]);
  });
});
