import { createAdsAdminApi } from "./ads";
import { createApiClient } from "./client";
import { createCmsAdminApi } from "./cms";
import { env } from "./instance";

/** Growth (ads + CMS) clients share the console cookie session; kept apart from instance.ts to avoid editing it. */
const client = createApiClient(env, navigator.language);

export const adsApi = createAdsAdminApi(client);
export const cmsApi = createCmsAdminApi(client);
