/** Clothing first (ADR-030 launch scope). Labels are i18n keys. */
export const CATEGORIES = [
  { id: "tops", labelKey: "shop.cat.tops" },
  { id: "bottoms", labelKey: "shop.cat.bottoms" },
  { id: "outer", labelKey: "shop.cat.outer" },
  { id: "knit", labelKey: "shop.cat.knit" },
] as const;

export type CategoryId = (typeof CATEGORIES)[number]["id"];
