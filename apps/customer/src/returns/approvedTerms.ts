import type { ReturnView } from "../api/returns";

export interface ReturnTerms {
  address: string;
  feeKrw: number;
}

/** Return address and fee the seller snapshot at approval (C-57). Null until approved. */
export function returnTermsOf(item: ReturnView): ReturnTerms | null {
  if (item.returnAddress === null || item.returnAddress.trim() === "") return null;
  return { address: item.returnAddress, feeKrw: item.returnFeeKrw ?? 0 };
}

/** Exchange item shipped by the seller: carrier and tracking are both set (C-57). */
export function exchangeShipmentOf(item: ReturnView): { carrier: string; trackingNo: string } | null {
  if (item.kind !== "EXCHANGE" || !item.pickupCarrier || !item.pickupTrackingNo) return null;
  return { carrier: item.pickupCarrier, trackingNo: item.pickupTrackingNo };
}
