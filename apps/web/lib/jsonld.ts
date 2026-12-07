import { inStock, type Product } from "./api";

const CONTEXT = "https://schema.org";

export type Crumb = { name: string; url: string };

export function organizationLd(name: string, url: string): Record<string, unknown> {
  return { "@context": CONTEXT, "@type": "Organization", name, url };
}

export function productLd(product: Product, url: string): Record<string, unknown> {
  const availability = inStock(product) ? "InStock" : "OutOfStock";
  return {
    "@context": CONTEXT,
    "@type": "Product",
    name: product.title,
    brand: product.brand,
    image: product.images,
    url,
    offers: {
      "@type": "Offer",
      price: product.priceKrw,
      priceCurrency: "KRW",
      availability: `https://schema.org/${availability}`,
      url,
      seller: { "@type": "Organization", name: product.seller.name },
    },
  };
}

export function breadcrumbLd(crumbs: Crumb[]): Record<string, unknown> {
  return {
    "@context": CONTEXT,
    "@type": "BreadcrumbList",
    itemListElement: crumbs.map((c, i) => ({ "@type": "ListItem", position: i + 1, name: c.name, item: c.url })),
  };
}

// Escapes < so user-provided strings cannot close the script tag.
export const jsonLdHtml = (data: Record<string, unknown>): string =>
  JSON.stringify(data).replace(/</g, "\\u003c").replace(/>/g, "\\u003e");
