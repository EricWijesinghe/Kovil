/** Sold out is stock 0 on the server; putting an option back on sale restores this count. */
// shortcut: restock to 1 on "On sale" (no per-option memory of the old count), PC sets the real stock, upgrade with a sold_out flag on variants.
export const RESTOCK_COUNT = 1;

export const isSoldOut = (stock: number): boolean => stock <= 0;

export const stockForToggle = (soldOut: boolean): number => (soldOut ? 0 : RESTOCK_COUNT);
