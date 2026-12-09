import type { Product } from "../api/types";

export interface ProductTextView {
  title: string;
  description: string;
  images: readonly string[];
}

/**
 * Translated view by default; the Korean original only when the product has one and the buyer asked for it.
 * Prices, sizes and numbers are never passed through here, so they always show the seller's values.
 */
export function productTextView(product: Product, showOriginal: boolean): ProductTextView {
  const useOriginal = showOriginal && product.originalAvailable === true;
  if (!useOriginal) {
    return { title: product.title, description: product.description ?? "", images: product.images };
  }
  return {
    title: product.originalTitle ?? product.title,
    description: product.originalDescription ?? product.description ?? "",
    images: product.originalImages ?? product.images,
  };
}
