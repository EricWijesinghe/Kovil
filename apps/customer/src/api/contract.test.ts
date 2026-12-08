import { describe, expect, it } from "vitest";
import type { components } from "@kovil/api/schema";
import { MOCK_PRODUCTS } from "../mock/catalog";

type ProductDetail = components["schemas"]["ProductDetail"];

// Non-optional ProductDetail fields in packages/api/openapi.yaml; the generated type enforces them at compile time.
const REQUIRED: (keyof ProductDetail)[] = ["id", "title", "brand", "category", "priceKrw", "fit", "images", "variants", "sizeChart", "seller"];

describe("mock catalog vs generated ProductDetail contract", () => {
  it("every mock product carries every required contract field", () => {
    expect(MOCK_PRODUCTS.length).toBeGreaterThan(0);
    for (const p of MOCK_PRODUCTS) for (const k of REQUIRED) expect(p).toHaveProperty(k);
  });
});
