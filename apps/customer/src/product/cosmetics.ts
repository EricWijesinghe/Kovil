import type { Product } from "../api/types";

export type CosmeticsBlock = NonNullable<Product["cosmetics"]>;

export interface CosmeticsView {
  /** Full ingredient list in the buyer's language (the Korean original when no translation exists). */
  ingredients: string;
  /** Korean original, only when it differs from the translated text. */
  original: string | null;
  expiryPeriod: string | null;
  manufacturer: string | null;
}

export function cosmeticsView(block: CosmeticsBlock): CosmeticsView {
  const ingredients = block.ingredients ?? block.originalIngredients;
  return {
    ingredients,
    original: ingredients === block.originalIngredients ? null : block.originalIngredients,
    expiryPeriod: block.expiryPeriod ?? null,
    manufacturer: block.manufacturer ?? null,
  };
}
