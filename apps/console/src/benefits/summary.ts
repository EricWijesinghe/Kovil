import type { BenefitsSummary } from "./api";

/** Values for the one-line benefits summary. Missing numbers count as zero. */
export type StatValues = {
  cost: string;
  coupon: string;
  points: string;
  commission: string;
};

const krw = (n: number | undefined): number => (Number.isFinite(n) ? (n as number) : 0);

export const formatKrw = (n: number | undefined): string => krw(n).toLocaleString("en-US");

/** Coupons and points are the benefit cost; commission is the platform's fee revenue. */
export function statValues(s: Partial<BenefitsSummary>): StatValues {
  const coupon = krw(s.couponCostKrw);
  const points = krw(s.pointsCostKrw);
  return {
    cost: formatKrw(coupon + points),
    coupon: formatKrw(coupon),
    points: formatKrw(points),
    commission: formatKrw(s.commissionRevenueKrw),
  };
}
