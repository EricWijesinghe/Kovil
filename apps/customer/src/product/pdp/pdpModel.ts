import { ApiError } from "../../api/client";
import type { SizeReference, SizeRow } from "../../api/types";
import { DEFAULT_REVIEW_POINTS_RULE, reviewPoints, type ReviewPointsRule } from "../../points/reviewPointsRule";

export type PdpTab = "details" | "ingredients" | "size" | "reviews" | "ootd" | "qna";
export type SizeSystem = "US" | "EU" | "UK" | "JP";
export const SIZE_SYSTEMS: readonly SizeSystem[] = ["US", "EU", "UK", "JP"];

/** Tab bar per prototype c-product: cosmetics get Ingredients instead of Size (c-product-beauty). */
export function tabsFor(isCosmetics: boolean): PdpTab[] {
  return isCosmetics ? ["details", "ingredients", "reviews", "ootd", "qna"] : ["details", "size", "reviews", "ootd", "qna"];
}

/** A product link to a removed or hidden item (404/410), as opposed to a network or server failure (c-error). */
export function isGone(error: unknown): boolean {
  return error instanceof ApiError && (error.status === 404 || error.status === 410);
}

const MEASURES = ["chestCm", "waistCm", "lengthCm", "shoulderCm", "sleeveCm"] as const;
export type Measure = (typeof MEASURES)[number];
const SYSTEM_KEY = { US: "us", EU: "eu", UK: "uk", JP: "jp" } as const;
const CM_PER_INCH = 2.54;

export interface SizeTableRow { converted: string; kr: string; cells: (number | undefined)[] }
export interface SizeTable { measures: Measure[]; rows: SizeTableRow[] }

/** Size tab table: the buyer's system and the Korean size, then every measurement column with data (C-25). */
export function sizeTable(rows: readonly SizeRow[], refs: readonly SizeReference[] | undefined, system: SizeSystem): SizeTable {
  const measures = MEASURES.filter((m) => rows.some((r) => r[m] !== undefined));
  return {
    measures,
    rows: rows.map((r) => {
      const ref = refs?.find((x) => x.size === r.size);
      return { converted: ref ? ref[SYSTEM_KEY[system]] : "–", kr: r.size, cells: measures.map((m) => r[m]) };
    }),
  };
}

export const toInch = (cm: number): string => (cm / CM_PER_INCH).toFixed(1);

/** Option sheet total: unit price times quantity, minus the coupon discount, never below zero. */
export function optionTotal(unitKrw: number, qty: number, discountKrw: number): { subtotal: number; discount: number; total: number } {
  const subtotal = unitKrw * qty;
  const discount = Math.min(Math.max(discountKrw, 0), subtotal);
  return { subtotal, discount, total: subtotal - discount };
}

export const clampQty = (qty: number, stock: number): number => Math.max(1, Math.min(qty, Math.max(stock, 1)));

/** Most a review of this item can earn at this price (info table Points row, 관-02). */
export function reviewPointsAt(priceKrw: number, rule: ReviewPointsRule = DEFAULT_REVIEW_POINTS_RULE): number {
  return reviewPoints(rule, priceKrw, true, rule.minChars);
}

/** Calendar date the order ships by when paid today: dispatch days counted from today. */
export function shipsBy(today: Date, dispatchDays: number): Date {
  const d = new Date(today.getTime());
  d.setDate(d.getDate() + dispatchDays);
  return d;
}
