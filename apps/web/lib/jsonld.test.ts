import { describe, expect, it } from "vitest";
import type { Product } from "./api";
import { jsonLdHtml, productLd, webSiteLd } from "./jsonld";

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

describe("productLd rating", () => {
  it("adds AggregateRating only when reviews exist", () => {
    const url = "https://kovil.example.test/ko/products/p1";
    const rated = productLd(product, url, { averageRating: 4.5, count: 12 });
    expect(rated.aggregateRating).toMatchObject({ ratingValue: 4.5, reviewCount: 12 });
    expect(productLd(product, url, { averageRating: null, count: 0 }).aggregateRating).toBeUndefined();
    expect(JSON.stringify(productLd(product, url)).includes("aggregateRating")).toBe(false);
  });
});

describe("webSiteLd", () => {
  it("declares a SearchAction with the search_term_string placeholder", () => {
    const ld = webSiteLd("KOVIL", "https://kovil.example.test/ko", "https://kovil.example.test/ko/search?q={search_term_string}");
    expect(ld["@type"]).toBe("WebSite");
    expect(ld.potentialAction).toMatchObject({ "@type": "SearchAction", "query-input": "required name=search_term_string" });
  });
});

describe("jsonLdHtml", () => {
  it("escapes angle brackets so data cannot close the script tag", () => {
    const html = jsonLdHtml({ name: "</script><script>alert(1)</script>" });
    expect(html).not.toContain("</script>");
  });
});
