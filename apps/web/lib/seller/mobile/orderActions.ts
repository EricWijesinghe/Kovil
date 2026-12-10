import type { SellerOrder } from "./api";

/** Sold-out reasons (mirrors SoldOutRequest in packages/api/openapi.yaml; same four as the seller app). */
export const SOLD_OUT_REASONS = ["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"] as const;
export type SoldOutReason = (typeof SOLD_OUT_REASONS)[number];

export const canMarkSoldOut = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID" || o.status === "PREPARING";
