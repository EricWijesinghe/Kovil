import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { addLine, cartCount, cartTotal, setQty, type CartLine } from "./math";

interface CartApi {
  lines: readonly CartLine[];
  count: number;
  total: number;
  add: (item: Parameters<typeof addLine>[1]) => void;
  setQuantity: (key: string, qty: number) => void;
}

const CartCtx = createContext<CartApi | null>(null);

/** Local cart state. Guest cart lives in memory until the cart API is wired (FR-CUS-009). */
export function CartProvider({ children }: { children: ReactNode }) {
  const [lines, setLines] = useState<CartLine[]>([]);
  const add = useCallback((item: Parameters<typeof addLine>[1]) => setLines((prev) => addLine(prev, item)), []);
  const setQuantity = useCallback((key: string, qty: number) => setLines((prev) => setQty(prev, key, qty)), []);
  const value = useMemo<CartApi>(
    () => ({ lines, count: cartCount(lines), total: cartTotal(lines), add, setQuantity }),
    [lines, add, setQuantity],
  );
  return <CartCtx.Provider value={value}>{children}</CartCtx.Provider>;
}

export function useCart(): CartApi {
  const ctx = useContext(CartCtx);
  if (!ctx) throw new Error("useCart must be used inside CartProvider");
  return ctx;
}
