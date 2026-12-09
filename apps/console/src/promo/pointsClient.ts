import { createApiClient } from "../api/client";
import { createPointsAdminApi } from "../api/points";
import { env } from "../api/instance";

/** Points admin client shared by the policy, totals and member panels. */
export const pointsApi = createPointsAdminApi(createApiClient(env, navigator.language));

/** Query keys: one prefix so a grant or reclaim refreshes totals and the member view together. */
export const POINTS_QUERY_KEY = ["points"];
export const POLICY_KEY = [...POINTS_QUERY_KEY, "policy"];
export const TOTALS_KEY = [...POINTS_QUERY_KEY, "totals"];
export const memberKey = (userId: number) => [...POINTS_QUERY_KEY, "member", userId];
