import type { SellerProductListItem } from "../../../api/catalog";

export interface ProductStatusView {
  labelKey: string;
  danger: boolean;
  /** Reviewer note, shown only for REJECTED; "" means no reason was given. */
  note: string | null;
}

/** What the seller product row shows for review status (the screen supplies the no-reason fallback). */
export function productStatusView(p: Pick<SellerProductListItem, "status" | "reviewNote">): ProductStatusView {
  const rejected = p.status === "REJECTED";
  return { labelKey: `seller.product.status.${p.status}`, danger: rejected, note: rejected ? (p.reviewNote ?? "") : null };
}
