import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { getCart, mergeGuestCart, removeCartItem, setCartQty } from "../api/commerce";
import type { Cart, CartSeller } from "../api/commerceTypes";
import { DEMO, USE_MOCK } from "../api/config";
import { useSession } from "../session/SessionProvider";
import { addLine, cartCount, cartTotal, setQty, type CartLine } from "./math";
import { demoCartLines } from "../mock/demo";
import { toCartLines, toMergeItems } from "./serverCart";

type AddItem = Parameters<typeof addLine>[1];

interface CartApi {
  lines: readonly CartLine[];
  /** Server cart grouped by seller, with the identity block each group must show before checkout. */
  sellers: readonly CartSeller[];
  count: number;
  total: number;
  /** True when the last server sync or mutation failed; the screen shows a retry state. */
  failed: boolean;
  add: (item: AddItem) => Promise<void>;
  setQuantity: (key: string, qty: number) => Promise<void>;
  reload: () => Promise<void>;
  /** Guest lines merged into the account cart on the last sign-in; 0 once the notice is dismissed (C-04). */
  mergedCount: number;
  dismissMerged: () => void;
}

const CartCtx = createContext<CartApi | null>(null);

/** Signed-in cart lives on the server (ADR-004 cart, §9.3); guests keep a local cart until the account is needed. */
export function CartProvider({ children }: { children: ReactNode }) {
  const { token } = useSession();
  const [lines, setLines] = useState<CartLine[]>(() => (DEMO ? demoCartLines() : []));
  const [sellers, setSellers] = useState<CartSeller[]>([]);
  const [failed, setFailed] = useState(false);
  const [mergedCount, setMergedCount] = useState(0);
  const remote = token !== undefined && !USE_MOCK;

  const applyServer = useCallback(async (run: () => Promise<Cart>) => {
    try {
      const cart = await run();
      setLines(toCartLines(cart));
      setSellers(cart.sellers);
      setFailed(false);
    } catch {
      setFailed(true);
    }
  }, []);

  const reload = useCallback(async () => {
    if (remote && token) await applyServer(() => getCart(token));
  }, [remote, token, applyServer]);

  // Last guest-side lines, kept so sign-in can merge them into the account cart.
  const guestLines = useRef<CartLine[]>([]);
  useEffect(() => {
    if (token === undefined) guestLines.current = [...lines];
  }, [lines, token]);

  // Sign-in: merge the guest cart once, then load the account cart.
  useEffect(() => {
    if (!remote || !token) return;
    const guest = guestLines.current;
    guestLines.current = [];
    if (guest.length === 0) {
      void reload();
      return;
    }
    setMergedCount(guest.length);
    void applyServer(() => mergeGuestCart(token, toMergeItems(guest)));
  }, [remote, token, reload, applyServer]);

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

  const dismissMerged = useCallback(() => setMergedCount(0), []);

  const value = useMemo<CartApi>(
    () => ({ lines, sellers, count: cartCount(lines), total: cartTotal(lines), failed, add, setQuantity, reload, mergedCount, dismissMerged }),
    [lines, sellers, failed, add, setQuantity, reload, mergedCount, dismissMerged],
  );
  return <CartCtx.Provider value={value}>{children}</CartCtx.Provider>;
}

export function useCart(): CartApi {
  const ctx = useContext(CartCtx);
  if (!ctx) throw new Error("useCart must be used inside CartProvider");
  return ctx;
}
