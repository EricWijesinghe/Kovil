import type { Product } from "./api";

/** Which version of a product page to show: the translated copy by default, the Korean original on request. */
export type ProductView = { title: string; images: string[]; showChip: boolean; showOriginal: boolean };

/** The original view only exists when a translation exists; the server reports that as originalAvailable. */
export function productView(product: Pick<Product, "title" | "images" | "originalTitle" | "originalImages" | "originalAvailable">, requested: string | undefined): ProductView {
  const showOriginal = requested === "original" && product.originalAvailable === true;
  return {
    title: (showOriginal ? product.originalTitle : undefined) ?? product.title,
    images: (showOriginal ? product.originalImages : undefined) ?? product.images,
    showChip: product.originalAvailable === true,
    showOriginal,
  };
}
