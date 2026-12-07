import type { CopyKey } from "./copy";

// Clothing-first taxonomy (ADR-029 storefront). Slugs are API-facing; labels are copy keys.
export const CATEGORY_SLUGS = ["tops", "bottoms", "outerwear", "dresses", "knitwear", "sportswear"] as const;

export type CategorySlug = (typeof CATEGORY_SLUGS)[number];

export const isCategorySlug = (value: string): value is CategorySlug => (CATEGORY_SLUGS as readonly string[]).includes(value);

export const CATEGORY_LABEL: Record<CategorySlug, CopyKey> = {
  tops: "catTops",
  bottoms: "catBottoms",
  outerwear: "catOuterwear",
  dresses: "catDresses",
  knitwear: "catKnitwear",
  sportswear: "catSportswear",
};
