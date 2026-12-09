import type { SellerItem } from "../api/types";

/** Sold-out cancellations above this share of orders raise a warning (service plan 2.13). */
export const SOLD_OUT_LIMIT_PERCENT = 5;

export const isAboveSoldOutLimit = (ratePercent: number): boolean => ratePercent > SOLD_OUT_LIMIT_PERCENT;

/** Sanction kinds staff can issue on a seller account (user-level trust sanctions). */
export const SELLER_SANCTION_KINDS = ["WARN", "SELLING_SUSPENSION", "ACCOUNT_SUSPENSION"] as const;

export type SellerTab = "ALL" | "PENDING";
export type SellerSort = "NONE" | "SOLD_OUT_DESC";

/** Pending review = seller KYC still waiting for an L2 decision. */
export const isPendingReview = (item: SellerItem): boolean => item.kyc === "PENDING_L2";

/** Sort comparator for the list; NONE keeps server order (returns 0). */
export const sellerSortCompare = (sort: SellerSort) => (a: SellerItem, b: SellerItem): number =>
  sort === "SOLD_OUT_DESC" ? b.soldOutRatePercent - a.soldOutRatePercent : 0;

/** Tab filter used by the sellers list. */
export const sellerTabFilter = (tab: SellerTab) => (item: SellerItem): boolean =>
  tab === "ALL" || isPendingReview(item);
