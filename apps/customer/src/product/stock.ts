/** Stock states drive both the colour/size chips and the buy button. Low is a visible nudge, not a block. */
export type StockState = "in" | "low" | "out";

/** shortcut: fixed low-stock threshold, move to a per-variant value from the API when stock levels are exposed. */
export const LOW_STOCK_THRESHOLD = 3;

export function stockState(stock: number): StockState {
  if (stock <= 0) return "out";
  return stock <= LOW_STOCK_THRESHOLD ? "low" : "in";
}
