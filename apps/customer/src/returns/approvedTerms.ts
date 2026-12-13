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

export interface ExchangeShipment {
  carrier: string;
  trackingNo: string;
  shippedAt: string;
}

/** Replacement waybill the seller entered after the exchange passed inspection (C-57, S-29). */
export function exchangeShipmentOf(item: ReturnView): ExchangeShipment | null {
  if (item.kind !== "EXCHANGE" || !item.exchangeCarrier || !item.exchangeTrackingNo || !item.exchangeShippedAt) return null;
  return { carrier: item.exchangeCarrier, trackingNo: item.exchangeTrackingNo, shippedAt: item.exchangeShippedAt };
}
