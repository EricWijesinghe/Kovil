import type { SellerOrder } from "../../api/commerceTypes";
import type { Payout } from "../../api/sellerMoney";
import type { Product } from "../../api/types";
import type { SellerDay } from "./dashboardApi";
import { canMarkShipped, deadlineState } from "../shipment";

export const LOW_STOCK_THRESHOLD = 3;
export const RANGE_DAYS = [7, 30] as const;
export type RangeDays = (typeof RANGE_DAYS)[number];

const DAY_MS = 86_400_000;

/** Inclusive ISO-day window ending at `today` (YYYY-MM-DD, Seoul day supplied by caller). */
export function dayWindow(days: RangeDays, today: string): { from: string; to: string } {
  const end = Date.parse(`${today}T00:00:00Z`);
  return { from: new Date(end - (days - 1) * DAY_MS).toISOString().slice(0, 10), to: today };
}

/** One value per calendar day in the window; days with no row count as zero. */
export function dailySeries(
  daily: SellerDay[],
  window: { from: string; to: string },
  pick: (d: SellerDay) => number,
): number[] {
  const byDay = new Map(daily.map((d) => [d.day, pick(d)]));
  const values: number[] = [];
  const start = Date.parse(`${window.from}T00:00:00Z`);
  const end = Date.parse(`${window.to}T00:00:00Z`);
  for (let t = start; t <= end; t += DAY_MS) {
    values.push(byDay.get(new Date(t).toISOString().slice(0, 10)) ?? 0);
  }
  return values;
}

/** Bar heights as a percent of the window maximum (0-100). An all-zero window gives all zeros. */
export function barPercents(values: number[]): number[] {
  const max = Math.max(0, ...values);
  return values.map((v) => (max === 0 ? 0 : Math.round((v / max) * 100)));
}

/** False when the window has no sales at all, so the chart shows its empty state. */
export const hasSales = (values: number[]): boolean => values.some((v) => v > 0);

/** Pending = proposed or approved but not yet sent; sent = already paid out. */
export function payoutTotals(payouts: Payout[]): { pendingKrw: number; sentKrw: number } {
  let pendingKrw = 0;
  let sentKrw = 0;
  for (const p of payouts) {
    if (p.status === "PROPOSED" || p.status === "APPROVED") pendingKrw += p.amountKrw;
    if (p.status === "SENT") sentKrw += p.amountKrw;
  }
  return { pendingKrw, sentKrw };
}

/** Orders waiting on the seller: paid or preparing, still shippable. */
export const shipQueue = (orders: SellerOrder[]): SellerOrder[] => orders.filter((o) => canMarkShipped(o));

/** Ship-queue orders due within a day (soon) or already past their dispatch deadline (overdue). */
export function deadlineCounts(orders: SellerOrder[], nowMs: number): { soon: number; overdue: number } {
  const counts = { soon: 0, overdue: 0 };
  for (const o of shipQueue(orders)) {
    const state = deadlineState(o.shipDueAt ?? null, nowMs);
    if (state === "soon") counts.soon += 1;
    if (state === "overdue") counts.overdue += 1;
  }
  return counts;
}

export interface LowStockRow {
  productId: string;
  title: string;
  variantId: string;
  size: string;
  color: string;
  stock: number;
}

/** Variants at or below the threshold, lowest stock first. Sold-out variants are included. */
export function lowStockRows(products: Pick<Product, "id" | "title" | "variants">[], threshold = LOW_STOCK_THRESHOLD): LowStockRow[] {
  const rows: LowStockRow[] = [];
  for (const p of products) {
    for (const v of p.variants) {
      if (v.stock <= threshold) {
        rows.push({ productId: p.id, title: p.title, variantId: v.id, size: v.size, color: v.color, stock: v.stock });
      }
    }
  }
  return rows.sort((a, b) => a.stock - b.stock);
}

/** Inline SVG polyline for a sparkline. Flat midline when there is no variation or under two points. */
export function sparklineSvg(values: number[], stroke: string, width = 240, height = 64): string {
  const pad = 4;
  const max = Math.max(...values);
  const min = Math.min(...values);
  const flat = max === min;
  const step = values.length > 1 ? width / (values.length - 1) : 0;
  const points = values.map((v, i) => {
    const x = (i * step).toFixed(1);
    const y = flat ? height / 2 : height - pad - ((v - min) / (max - min)) * (height - 2 * pad);
    return `${x},${y.toFixed(1)}`;
  });
  const path = points.length > 0 ? `M${points.join(" L")}` : "";
  return [
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}">`,
    `<path d="${path}" fill="none" stroke="${stroke}" stroke-width="2" stroke-linejoin="round" stroke-linecap="round"/>`,
    `</svg>`,
  ].join("");
}

/** Data URI for expo-image, same pattern as src/mock/art.ts. */
export const sparklineUri = (values: number[], stroke: string): string =>
  `data:image/svg+xml;charset=utf-8,${encodeURIComponent(sparklineSvg(values, stroke))}`;

export type TodayTileKey = "newOrders" | "invoiceMissing" | "questions" | "lowStock";
export interface TodayTile {
  key: TodayTileKey;
  count: number;
  route: "/(seller)/orders" | "/(seller)/qna" | "/(seller)/products";
  /** Pink only when the number is work the seller has to clear now. */
  actionable: boolean;
}

/** Seller home to-do tiles (S-17). Each tile opens the list that resolves it. */
export function todayTiles(
  orders: Pick<SellerOrder, "status" | "shipment">[],
  questions: number,
  lowStock: number,
): TodayTile[] {
  const newOrders = orders.filter((o) => o.status === "PAID").length;
  const invoiceMissing = orders.filter((o) => o.status === "PREPARING" && !o.shipment).length;
  return [
    { key: "newOrders", count: newOrders, route: "/(seller)/orders", actionable: newOrders > 0 },
    {
      key: "invoiceMissing",
      count: invoiceMissing,
      route: "/(seller)/orders",
      actionable: invoiceMissing > 0,
    },
    { key: "questions", count: questions, route: "/(seller)/qna", actionable: questions > 0 },
    { key: "lowStock", count: lowStock, route: "/(seller)/products", actionable: false },
  ];
}
