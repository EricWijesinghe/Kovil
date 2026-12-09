import type { SellerProductListItem } from "../../../api/catalog";
import { pNumber, totalStock } from "./listView";

const HEADER = ["P-number", "Title", "Category", "Price (KRW)", "Stock", "Status", "Discount (%)", "Registered"];
/** Byte order mark, so Excel reads the Korean text as UTF-8. */
const BOM = "\uFEFF";

/** One CSV cell. Text that Excel would run as a formula gets a leading quote; quotes and line breaks are escaped. */
export function csvCell(value: string | number): string {
  const text = String(value);
  const safe = /^[=+\-@\t\r]/.test(text) ? `'${text}` : text;
  return /[",\r\n]/.test(safe) ? `"${safe.replace(/"/g, '""')}"` : safe;
}

/** Product list as CSV (opens in Excel). Rows follow the list order given. */
export function toCsv(items: readonly SellerProductListItem[]): string {
  const rows = items.map((p) => [
    pNumber(p.id),
    p.title,
    p.category,
    p.priceKrw,
    totalStock(p),
    p.status,
    p.activeDiscount?.percent ?? "",
    p.createdAt ? p.createdAt.slice(0, 10) : "",
  ]);
  return [HEADER, ...rows].map((r) => r.map(csvCell).join(",")).join("\r\n");
}

/** Web only: saves the list as a CSV file that Excel opens. */
export function downloadProductsCsv(items: readonly SellerProductListItem[]): void {
  const blob = new Blob([BOM + toCsv(items)], { type: "text/csv;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = "kovil-products.csv";
  link.click();
  URL.revokeObjectURL(url);
}
