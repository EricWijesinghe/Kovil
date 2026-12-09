import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";
import type { Cart, CartItem, CheckoutOrder, SellerOrder } from "./commerceTypes";

// Compile-time: these literals must satisfy the generated contract types (checked by `tsc --noEmit`).
const cartFixture = {
  sellers: [{ sellerId: "s1", identity: { name: "n", representative: "r", mailOrderNo: "m", businessNo: "b", contact: "c", address: "a" }, subtotalKrw: 1, shippingKrw: 0, items: [] }],
  itemCount: 0,
  totalKrw: 0,
  currency: "KRW",
} satisfies Cart;

const checkoutFixture = {
  orderId: "o1", status: "CREATED", amountKrw: 1, orderName: "x", expiresAt: "t",
  toss: { clientKey: "k", orderId: "o1", amount: 1, orderName: "x", successUrl: "s", failUrl: "f", customerKey: "c" },
} satisfies CheckoutOrder;

// Keys the mock server must return; typed as keyof so a renamed contract field breaks compilation.
const CART_ITEM_KEYS: ReadonlyArray<keyof CartItem> = [
  "skuId", "productId", "productTitle", "size", "color", "qty", "unitPriceKrw", "lineTotalKrw", "available", "availableStock",
];
const SELLER_ORDER_KEYS: ReadonlyArray<keyof SellerOrder> = ["id", "status", "subtotalKrw", "items", "shipment"];

type MockMapping = { request: { urlPath: string }; response: { jsonBody: unknown } };
const mappingsFile = JSON.parse(
  readFileSync(new URL("../../../../mocks/wiremock/mappings/commerce-cart-order.json", import.meta.url), "utf8"),
) as { mappings: MockMapping[] };

const bodyFor = (urlPath: string): Record<string, unknown> => {
  const found = mappingsFile.mappings.find((m) => m.request.urlPath === urlPath);
  if (!found) throw new Error(`no WireMock mapping for ${urlPath}`);
  return found.response.jsonBody as Record<string, unknown>;
};

describe("commerce contract (WireMock mocks vs generated types)", () => {
  it("typed fixtures agree with the contract enums", () => {
    expect(cartFixture.currency).toBe("KRW");
    expect(checkoutFixture.status).toBe("CREATED");
  });

  it("cart mock carries every CartItem field", () => {
    const cart = bodyFor("/v1/cart") as unknown as Cart;
    expect(cart.currency).toBe("KRW");
    for (const seller of cart.sellers) {
      for (const item of seller.items) {
        for (const key of CART_ITEM_KEYS) expect(item).toHaveProperty(key);
      }
    }
  });

  it("checkout mock matches CheckoutOrder with Toss params", () => {
    const checkout = bodyFor("/v1/orders") as unknown as CheckoutOrder;
    expect(checkout.status).toBe(checkoutFixture.status);
    expect(Object.keys(checkout.toss).sort()).toEqual(Object.keys(checkoutFixture.toss).sort());
  });

  it("seller-order mock carries every SellerOrder field", () => {
    const order = bodyFor("/v1/seller/orders/so-mock-1/preparing") as unknown as SellerOrder;
    for (const key of SELLER_ORDER_KEYS) expect(order).toHaveProperty(key);
  });
});
