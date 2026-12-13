import type { SellerProductListItem } from "../../../api/catalog";
import { isSoldOut } from "../../soldOut";

export interface ProductStatusView {
  labelKey: string;
  danger: boolean;
  /** Reviewer note, shown only for REJECTED or TAKEN_DOWN; "" means no reason was given. */
  note: string | null;
}

/** What the seller product row shows for review status (the screen supplies the no-reason fallback). */
export function productStatusView(p: Pick<SellerProductListItem, "status" | "reviewNote">): ProductStatusView {
  const flagged = p.status === "REJECTED" || p.status === "TAKEN_DOWN";
  return { labelKey: `seller.product.status.${p.status}`, danger: flagged, note: flagged ? (p.reviewNote ?? "") : null };
}

/** Status tabs of the seller product list (s-products). */
export type ProductTab = "ALL" | "ON_SALE" | "SOLD_OUT" | "STOPPED" | "DELETED";
export const PRODUCT_TABS: readonly ProductTab[] = ["ALL", "ON_SALE", "SOLD_OUT", "STOPPED", "DELETED"];

/** `?tab=` from a deep link (the Today deleted-products card); anything unknown opens ALL. */
export function parseProductTab(raw: unknown): ProductTab {
  const value = Array.isArray(raw) ? raw[0] : raw;
  return PRODUCT_TABS.find((tab) => tab === value) ?? "ALL";
}

export const totalStock = (p: Pick<SellerProductListItem, "variants">): number => p.variants.reduce((sum, v) => sum + v.stock, 0);

/** LIVE with no stock left is sold out, not on sale (the prototype counts them apart). */
export const isSoldOutProduct = (p: Pick<SellerProductListItem, "status" | "variants">): boolean =>
  p.status === "LIVE" && isSoldOut(totalStock(p));

export function matchesTab(p: Pick<SellerProductListItem, "status" | "variants">, tab: ProductTab): boolean {
  switch (tab) {
    case "ALL":
      return true;
    case "ON_SALE":
      return p.status === "LIVE" && !isSoldOutProduct(p);
    case "SOLD_OUT":
      return isSoldOutProduct(p);
    case "STOPPED":
      return p.status === "PAUSED";
    case "DELETED":
      return p.status === "TAKEN_DOWN";
  }
}

/** P-number shown in the list: the first eight hex digits of the product id. */
export const pNumber = (id: string): string => `P-${id.replace(/-/g, "").slice(0, 8).toUpperCase()}`;

export interface ProductFilter {
  tab: ProductTab;
  /** Free text, matched against the title and the P-number; blank matches everything. */
  query: string;
  /** Category name; "" means all categories. */
  category: string;
}

export function filterProducts<T extends SellerProductListItem>(items: readonly T[], f: ProductFilter): T[] {
  const needle = f.query.trim().toLowerCase();
  return items.filter(
    (p) =>
      matchesTab(p, f.tab) &&
      (f.category === "" || p.category === f.category) &&
      (needle === "" || p.title.toLowerCase().includes(needle) || pNumber(p.id).toLowerCase().includes(needle)),
  );
}

/** Distinct category names in list order, for the category chips. */
export function categoriesOf(items: readonly Pick<SellerProductListItem, "category">[]): string[] {
  return [...new Set(items.map((p) => p.category).filter((c) => c !== ""))];
}
