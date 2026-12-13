/** Tabs of the one 쿠폰·포인트 screen; kept apart from the screen so the router can validate `?tab=` without loading it. */
export type CouponsPointsTab = "coupons" | "points";
export const COUPONS_POINTS_TABS: readonly CouponsPointsTab[] = ["coupons", "points"];
