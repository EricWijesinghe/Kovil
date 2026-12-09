/** The first order is the only order in the member's list, with no further page. */
export function isFirstOrder(page: { items: unknown[]; nextCursor: string | null }): boolean {
  return page.items.length === 1 && page.nextCursor === null;
}
