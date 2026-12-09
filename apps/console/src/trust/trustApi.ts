import { createApiClient } from "../api/client";
import { env } from "../api/instance";
import { createTrustApi } from "../api/trust";

export const trustApi = createTrustApi(createApiClient(env, navigator.language));
