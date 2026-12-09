import type { Product } from "../api/types";

/** What the product page shows: the translated text by default, the Korean original when the chip is on. */
export type TranslationView = { title: string; description: string; images: string[]; chipKey: string | null };

/** The Translated/Original chip only exists when a translation exists (the server reports originalAvailable). */
export function translationView(product: Product, requested: boolean): TranslationView {
  const available = product.originalAvailable === true;
  const original = requested && available;
  const chipKey = available ? (original ? "pdp.chip.original" : "pdp.chip.translated") : null;
  return {
    title: (original ? product.originalTitle : undefined) ?? product.title,
    description: (original ? product.originalDescription : product.description) ?? "",
    images: (original ? product.originalImages : undefined) ?? product.images,
    chipKey,
  };
}
