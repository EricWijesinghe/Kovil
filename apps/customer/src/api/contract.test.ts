import { afterEach, describe, expect, it, vi } from "vitest";
import type { components } from "@kovil/api/schema";
import { LINEN_SHIRT } from "../__tests__/fixtures/products";

// api/client reads the React Native global __DEV__, which node does not define.
vi.hoisted(() => {
  Object.assign(globalThis, { __DEV__: false });
  process.env.EXPO_PUBLIC_API_URL = "https://api.test";
});
import { getProduct } from "./catalog";

type ProductDetail = components["schemas"]["ProductDetail"];

// Non-optional ProductDetail fields in packages/api/openapi.yaml; the generated type enforces them at compile time.
const REQUIRED: (keyof ProductDetail)[] = ["id", "title", "brand", "category", "priceKrw", "fit", "images", "variants", "sizeChart", "seller"];

describe("getProduct vs generated ProductDetail contract", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("requests the product path and returns every required contract field", async () => {
    const fetchMock = vi.fn(async () => Response.json(LINEN_SHIRT));
    vi.stubGlobal("fetch", fetchMock);
    const p = await getProduct("p-linen-shirt", "en");
    expect(fetchMock).toHaveBeenCalledWith("https://api.test/v1/products/p-linen-shirt", expect.objectContaining({ method: "GET" }));
    for (const k of REQUIRED) expect(p).toHaveProperty(k);
  });
});
