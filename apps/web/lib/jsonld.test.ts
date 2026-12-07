import { describe, expect, it } from "vitest";
import type { Product } from "./api";
import { jsonLdHtml, productLd } from "./jsonld";

const product: Product = {
  id: "p1",
  title: "Linen shirt",
  brand: "Shop",
  category: "tops",
  priceKrw: 39000,
  fit: "regular",
  images: ["https://media.example.test/p1.webp"],
  variants: [{ id: "v1", size: "M", color: "white", stock: 0 }],
  sizeChart: [],
  seller: { name: "Shop", representative: "Kim", mailOrderNo: "x", businessNo: "y", contact: "z" },
};

describe("productLd", () => {
  it("emits an OutOfStock KRW offer with integer price", () => {
    const ld = productLd(product, "https://kovil.example.test/ko/products/p1");
    const offers = ld.offers as Record<string, unknown>;
    expect(offers.price).toBe(39000);
    expect(offers.priceCurrency).toBe("KRW");
    expect(offers.availability).toBe("https://schema.org/OutOfStock");
  });
});

describe("jsonLdHtml", () => {
  it("escapes angle brackets so data cannot close the script tag", () => {
    const html = jsonLdHtml({ name: "</script><script>alert(1)</script>" });
    expect(html).not.toContain("</script>");
  });
});
