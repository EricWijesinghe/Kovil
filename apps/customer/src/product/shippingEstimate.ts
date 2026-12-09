export const DISPATCH_DAYS = { min: 1, max: 3 } as const;

export interface ShippingEstimate {
  feeKrw: number;
  free: boolean;
  days: typeof DISPATCH_DAYS;
}

/** The seller's server-quoted fee at this price; cart and checkout charge the same quote. */
export function shippingEstimate(feeKrw: number): ShippingEstimate {
  return { feeKrw, free: feeKrw === 0, days: DISPATCH_DAYS };
}
