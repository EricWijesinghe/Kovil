import type { ImageTranslation } from "../wizard/sellerApi";

/** i18n key under seller.reg.image.* for one image's translation status (null = not yet translated). */
export const imageStatusKey = (item: Pick<ImageTranslation, "status">): string => {
  switch (item.status) {
    case "TRANSLATED":
      return "seller.reg.image.done";
    case "UNAVAILABLE":
      return "seller.reg.image.needsCheck";
    case "SKIPPED":
      return "seller.reg.image.skipped";
    default:
      return "seller.reg.image.pending";
  }
};

/** The picture shown in the translated column: the translated image, else the original (buyer fallback). */
export const shownTranslation = (item: Pick<ImageTranslation, "sourceUrl" | "translatedUrl">): string =>
  item.translatedUrl ?? item.sourceUrl;

/** Replaces one image in the list after a retranslate or skip answer. */
export const replaceImage = (list: readonly ImageTranslation[], next: ImageTranslation): ImageTranslation[] =>
  list.map((item) => (item.imageId === next.imageId ? next : item));
