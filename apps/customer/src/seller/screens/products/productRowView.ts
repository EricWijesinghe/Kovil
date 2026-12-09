import type { SellerProductListItem } from "../../../api/catalog";

type Translate = (key: string, args?: Record<string, string | number>) => string;

/** Discount column text: "18% · until 12/14", or a dash when no period discount is open. */
export function discountCellLabel(p: Pick<SellerProductListItem, "activeDiscount">, t: Translate): string {
  const d = p.activeDiscount;
  if (!d) return t("seller.productList.noDiscount");
  return `${t("sellerDiscount.rate", { percent: d.percent })} · ${t("sellerDiscount.activeUntil", { date: formatShortDate(d.endsAt) })}`;
}

/** Short local date, "12/8" style (month/day). */
export function formatShortDate(iso: string): string {
  const d = new Date(iso);
  return `${d.getMonth() + 1}/${d.getDate()}`;
}

/** Registration column: local date, or the fallback when the product has no date. */
export function formatListDate(iso: string | undefined, fallback: string): string {
  if (!iso) return fallback;
  const d = new Date(iso);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}
