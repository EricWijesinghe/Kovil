import { createApiClient } from "../api/client";
import { createPromoAdminApi } from "../api/promo";
import { env } from "../api/instance";

/** Coupon admin client shared by the coupon list and the seller review tab. */
export const promoApi = createPromoAdminApi(createApiClient(env, navigator.language));

/** Prefix shared by every coupon query, so one invalidation refreshes all coupon tabs. */
export const PROMO_QUERY_KEY = ["promo", "coupons"];
