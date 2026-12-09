/** Wishlist count for the My page stat cell (C-67..C-69 row). Shows "N+" when more pages exist. */
export function wishlistCountLabel(page: { items: unknown[]; nextCursor: string | null }): string {
  return page.nextCursor ? `${page.items.length}+` : String(page.items.length);
}
