import type { ApiClient } from "./client";

// Shapes follow docs/openapi-pending/flags-perms.yaml (FeatureFlag, FlagUpdate).
export interface FeatureFlag {
  key: string;
  enabled: boolean;
  rolloutPct: number;
  targetRoles: string[];
  targetLocales: string[];
  killSwitch: boolean;
  updatedAt: string;
  updatedBy: string | null;
}

export interface FlagUpdate {
  enabled: boolean;
  rolloutPct: number;
  targetRoles: string[];
  targetLocales: string[];
  killSwitch: boolean;
}

/** Result of POST /v1/admin/ops/feature-checks/{key} (FeatureCheckResult). */
export interface FeatureCheckResult {
  key: string;
  ok: boolean;
  ranAt: string;
}

/** DEVELOPER-only flag admin. Server enforces flag:read / flag:write; the screen gate is UX only. */
export const createFlagsApi = (api: ApiClient) => ({
  list: () => api.get<FeatureFlag[]>("/v1/admin/feature-flags"),
  save: (key: string, body: FlagUpdate) =>
    api.send<FeatureFlag>("POST", `/v1/admin/feature-flags/${encodeURIComponent(key)}`, body),
  runCheck: (key: string) =>
    api.send<FeatureCheckResult>("POST", `/v1/admin/ops/feature-checks/${encodeURIComponent(key)}`),
});
