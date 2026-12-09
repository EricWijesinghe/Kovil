import type { SellerOrder } from "../api/commerceTypes";

/** Sold-out reasons the seller picks from (prototype s-soldout); mirrors SoldOutRequest in openapi.yaml. */
export const SOLD_OUT_REASONS = ["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"] as const;
export type SoldOutReason = (typeof SOLD_OUT_REASONS)[number];

export const DEFAULT_SOLD_OUT_REASON: SoldOutReason = "OUT_OF_STOCK";

/** Sold-out cancel is open until the group ships (spec 2.13: payment completed or preparing). */
export const canMarkSoldOut = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID" || o.status === "PREPARING";
