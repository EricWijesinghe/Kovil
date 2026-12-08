import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { getCart, removeCartItem, setCartQty } from "../api/commerce";
import type { Cart, CartSeller } from "../api/commerceTypes";
import { DEMO, USE_MOCK } from "../api/config";
import { useSession } from "../session/SessionProvider";
import { addLine, cartCount, cartTotal, setQty, type CartLine } from "./math";
import { demoCartLines } from "../mock/demo";
import { toCartLines } from "./serverCart";

type AddItem = Parameters<typeof addLine>[1];

interface CartApi {
  lines: readonly CartLine[];
  /** Server cart grouped by seller, with the identity block each group must show before checkout. */
  sellers: readonly CartSeller[];
  count: number;
  total: number;
  /** True when the last server sync or mutation failed; the screen shows a retry state. */
  failed: boolean;
  /** True only while the first server cart fetch (or a reload) is in flight; drives the skeleton. */
  loading: boolean;
  add: (item: AddItem) => Promise<void>;
  setQuantity: (key: string, qty: number) => Promise<void>;
  reload: () => Promise<void>;
}

const CartCtx = createContext<CartApi | null>(null);

/** Signed-in cart lives on the server (ADR-004 cart, §9.3); guests keep a local cart until the account is needed. */
export function CartProvider({ children }: { children: ReactNode }) {
  const { token } = useSession();
  const [lines, setLines] = useState<CartLine[]>(() => (DEMO ? demoCartLines() : []));
  const [sellers, setSellers] = useState<CartSeller[]>([]);
  const [failed, setFailed] = useState(false);
  const remote = token !== undefined && !USE_MOCK;
  const [loading, setLoading] = useState(remote);

  const applyServer = useCallback(async (run: () => Promise<Cart>) => {
    try {
      const cart = await run();
      setLines(toCartLines(cart));
      setSellers(cart.sellers);
      setFailed(false);
    } catch {
      setFailed(true);
    } finally {
      setLoading(false);
    }
  }, []);

  const reload = useCallback(async () => {
    if (!remote || !token) {
      setLoading(false);
      return;
    }
    setLoading(true);
    await applyServer(() => getCart(token));
  }, [remote, token, applyServer]);

  useEffect(() => {
    void reload();
  }, [reload]);

  const add = useCallback(async (item: AddItem) => {
    if (!remote || !token) {
      setLines((prev) => addLine(prev, item));
      return;
    }
    const existing = lines.find((l) => l.variantId === item.variantId);
    const qty = Math.min((existing?.qty ?? 0) + (item.qty ?? 1), item.stock);
    await applyServer(() => setCartQty(token, item.variantId, qty));
  }, [remote, token, lines, applyServer]);

  const setQuantity = useCallback(async (key: string, qty: number) => {
    const line = lines.find((l) => l.key === key);
    if (!remote || !token || !line) {
      setLines((prev) => setQty(prev, key, qty));
      return;
    }
    await applyServer(() => (qty <= 0 ? removeCartItem(token, line.variantId) : setCartQty(token, line.variantId, qty)));
  }, [remote, token, lines, applyServer]);

  const value = useMemo<CartApi>(
    () => ({ lines, sellers, count: cartCount(lines), total: cartTotal(lines), failed, loading, add, setQuantity, reload }),
    [lines, sellers, failed, loading, add, setQuantity, reload],
  );
  return <CartCtx.Provider value={value}>{children}</CartCtx.Provider>;
}

export function useCart(): CartApi {
  const ctx = useContext(CartCtx);
  if (!ctx) throw new Error("useCart must be used inside CartProvider");
  return ctx;
}
