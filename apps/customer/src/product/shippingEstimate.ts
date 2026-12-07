/** shortcut: thresholds and fee are hardcoded KRW values, replace with the shipping quote from the API when it exists. */
export const FREE_SHIPPING_KRW = 50_000;
export const STANDARD_FEE_KRW = 3_000;
export const DISPATCH_DAYS = { min: 1, max: 3 } as const;

export interface ShippingEstimate {
  feeKrw: number;
  free: boolean;
  days: typeof DISPATCH_DAYS;
}

export function shippingEstimate(priceKrw: number): ShippingEstimate {
  const free = priceKrw >= FREE_SHIPPING_KRW;
  return { feeKrw: free ? 0 : STANDARD_FEE_KRW, free, days: DISPATCH_DAYS };
}
