import type { ImageTranslation } from "../../wizard/sellerApi";

/** Mirrors the server limit (ProductDraftValidator.MAX_TITLE). */
export const TITLE_MAX = 200;

/** Returns the i18n code for an invalid English name, or null when it can be saved. */
export function titleEnError(title: string): "titleInvalid" | null {
  const v = title.trim();
  return v.length > 0 && v.length <= TITLE_MAX ? null : "titleInvalid";
}

/** Swaps one position in place of the list, keeping image order. */
export function replaceImage(items: ImageTranslation[], next: ImageTranslation): ImageTranslation[] {
  return items.map((i) => (i.position === next.position ? next : i));
}

/** Local mirror of "번역 안 함": the server stores no translated image for the position. */
export const skippedImage = (item: ImageTranslation): ImageTranslation => ({ ...item, translatedUrl: null, status: "UNAVAILABLE" });
