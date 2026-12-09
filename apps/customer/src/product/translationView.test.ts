import { describe, expect, it } from "vitest";
import type { Product } from "../api/types";
import { productTextView } from "./translationView";

const base = {
  id: "p1", title: "[Wool 50] Half coat", brand: "MIXXO", category: "Outer", priceKrw: 79920, fit: "REGULAR",
  images: ["https://cdn.test/t1.jpg"], variants: [], sizeChart: [], seller: {}, description: "A soft coat.",
} as unknown as Product;

describe("productTextView", () => {
  it("shows the translated title, description and images by default", () => {
    const withOrig = { ...base, originalAvailable: true, originalTitle: "[울50] 하프코트", originalDescription: "부드러운 코트", originalImages: ["https://cdn.test/o1.jpg"] };
    expect(productTextView(withOrig, false)).toEqual({ title: "[Wool 50] Half coat", description: "A soft coat.", images: ["https://cdn.test/t1.jpg"] });
  });

  it("switches title, description and images to the Korean original", () => {
    const withOrig = { ...base, originalAvailable: true, originalTitle: "[울50] 하프코트", originalDescription: "부드러운 코트", originalImages: ["https://cdn.test/o1.jpg"] };
    expect(productTextView(withOrig, true)).toEqual({ title: "[울50] 하프코트", description: "부드러운 코트", images: ["https://cdn.test/o1.jpg"] });
  });

  it("ignores the original flag when no original exists", () => {
    expect(productTextView({ ...base, originalAvailable: false }, true).title).toBe("[Wool 50] Half coat");
  });

  it("falls back to the current text for missing original fields", () => {
    const partial = { ...base, originalAvailable: true };
    expect(productTextView(partial, true)).toEqual({ title: "[Wool 50] Half coat", description: "A soft coat.", images: ["https://cdn.test/t1.jpg"] });
  });

  it("returns an empty description when none is stored", () => {
    expect(productTextView({ ...base, description: undefined } as unknown as Product, false).description).toBe("");
  });
});
