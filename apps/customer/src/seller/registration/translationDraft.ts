/** Longest English product title the catalog accepts (matches the backend title limit). */
export const EN_TITLE_MAX = 200;

/** Error key under seller.reg.translation.error.*, or null when the English title may be saved. */
export function englishTitleError(raw: string): "titleRequired" | "titleTooLong" | null {
  const value = raw.trim();
  if (value === "") return "titleRequired";
  return value.length > EN_TITLE_MAX ? "titleTooLong" : null;
}
