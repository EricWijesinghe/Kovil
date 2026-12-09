/** s-reg cosmetics (S-12): required labelling for the beauty category. Attribute keys match the server schema. */
export const BEAUTY_SLUG = "beauty";

export interface CosmeticsDraft {
  ingredients: string;
  expiryDate: string;
  manufacturer: string;
}

export const emptyCosmetics: CosmeticsDraft = { ingredients: "", expiryDate: "", manufacturer: "" };

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

/** Required cosmetics fields; other categories have none. Returns i18n keys under seller.reg.error.*. */
export function cosmeticsErrors(categorySlug: string, c: CosmeticsDraft): string[] {
  if (categorySlug !== BEAUTY_SLUG) return [];
  return [
    ...(c.ingredients.trim() === "" ? ["ingredientsRequired"] : []),
    ...(!DATE_PATTERN.test(c.expiryDate.trim()) ? ["expiryRequired"] : []),
    ...(c.manufacturer.trim() === "" ? ["manufacturerRequired"] : []),
  ];
}

/** Attribute entries for the PUT attributes call. Empty for other categories. */
export function cosmeticsAttributes(categorySlug: string, c: CosmeticsDraft): Record<string, unknown> {
  if (categorySlug !== BEAUTY_SLUG) return {};
  return {
    ingredients: c.ingredients.trim(),
    expiry_date: c.expiryDate.trim(),
    manufacturer: c.manufacturer.trim(),
  };
}
