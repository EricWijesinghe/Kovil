import { describe, expect, it } from "vitest";
import type { SellerProduct } from "../productApi";
import { canResume, draftFromProduct } from "./resumeRules";

const product = {
  id: "p1",
  title: "울 자켓",
  brand: "디어민",
  description: "따뜻해요",
  categoryId: "c3",
  priceKrw: 64400,
  compareAtKrw: null,
  images: ["https://cdn.example/a.jpg"],
  variants: [{ id: "v1", size: "55", color: "블랙", stock: 12 }],
  sizeChart: [{ size: "55", chestCm: 56, lengthCm: 58 }],
  shipping: { shipDueDays: 4, shippingFeeKrw: 0 },
  status: "DRAFT",
} as unknown as SellerProduct;
const leaves = [{ id: "c3", slug: "jacket", label: "여성 › 자켓" }];

describe("canResume", () => {
  it("reopens drafts only", () => {
    expect(canResume({ status: "DRAFT" })).toBe(true);
    expect(canResume({ status: "LIVE" })).toBe(false);
  });
});

describe("draftFromProduct", () => {
  it("restores steps 1-4 and keeps the id so saves PATCH the same draft", () => {
    const draft = draftFromProduct(product, leaves);
    expect(draft.productId).toBe("p1");
    expect(draft.basic).toEqual({ title: "울 자켓", brand: "디어민", categoryId: "c3", categorySlug: "jacket", categoryPath: "여성 › 자켓", priceKrw: "64400", description: "따뜻해요" });
    expect(draft.shipping).toEqual({ shipDueDays: "4", shippingMode: "free", shippingFeeKrw: "" });
    expect(draft.variants).toEqual([{ size: "55", color: "블랙", stock: "12" }]);
    expect(draft.measures).toEqual({ "55": { chestCm: "56", waistCm: "", lengthCm: "58" } });
    expect(draft.images).toEqual(["https://cdn.example/a.jpg"]);
  });
  it("leaves the category blank when it is no longer a leaf, so step 1 asks again", () => {
    expect(draftFromProduct({ ...product, categoryId: "gone" }, leaves).basic.categoryId).toBe("");
  });
});
