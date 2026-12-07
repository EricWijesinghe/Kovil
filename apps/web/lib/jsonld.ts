import { inStock, type Product } from "./api";

const CONTEXT = "https://schema.org";

export type Crumb = { name: string; url: string };
export type Rating = { averageRating: number | null; count: number };

export function organizationLd(name: string, url: string): Record<string, unknown> {
  return { "@context": CONTEXT, "@type": "Organization", name, url };
}

// Target must be a real route; the search page is disallowed in robots.ts and not built yet.
export function webSiteLd(name: string, url: string, searchUrlTemplate: string): Record<string, unknown> {
  return {
    "@context": CONTEXT,
    "@type": "WebSite",
    name,
    url,
    potentialAction: {
      "@type": "SearchAction",
      target: { "@type": "EntryPoint", urlTemplate: searchUrlTemplate },
      "query-input": "required name=search_term_string",
    },
  };
}

/** Rating is emitted only when reviews exist and are visible on the page (search-engine guideline). */
const aggregateRatingLd = (rating?: Rating): Record<string, unknown> | undefined =>
  rating && rating.count > 0 && rating.averageRating !== null
    ? { "@type": "AggregateRating", ratingValue: rating.averageRating, reviewCount: rating.count, bestRating: 5, worstRating: 1 }
    : undefined;

export function productLd(product: Product, url: string, rating?: Rating): Record<string, unknown> {
  const availability = inStock(product) ? "InStock" : "OutOfStock";
  return {
    "@context": CONTEXT,
    "@type": "Product",
    name: product.title,
    brand: product.brand,
    image: product.images,
    url,
    aggregateRating: aggregateRatingLd(rating),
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
