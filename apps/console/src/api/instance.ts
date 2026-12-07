import { createAdminApi } from "./admin";
import { createApiClient } from "./client";
import { parseEnv } from "../config/env";

/** Throws at module load when env is missing or unsafe (fail fast, ADR-035 origin split). */
export const env = parseEnv(import.meta.env, window.location.origin);

/** Raw HTTP client (get/send) for screens that call endpoints outside the admin facade. */
export const client = createApiClient(env, navigator.language);
export const api = createAdminApi(client);
