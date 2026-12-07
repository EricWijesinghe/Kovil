import type { ApiClient } from "./client";

// Shapes follow docs/openapi-pending/flags-perms.yaml (FeatureFlag, FlagUpdate, MyPermissions).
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

export interface MyPermissions {
  roles: string[];
  permissions: string[];
}

/** DEVELOPER-only flag admin. Server enforces flag:read / flag:write; the screen gate is UX only. */
export const createFlagsApi = (api: ApiClient) => ({
  list: () => api.get<FeatureFlag[]>("/v1/admin/feature-flags"),
  save: (key: string, body: FlagUpdate) =>
    api.send<FeatureFlag>("POST", `/v1/admin/feature-flags/${encodeURIComponent(key)}`, body),
  myPermissions: () => api.get<MyPermissions>("/v1/me/permissions"),
});

/** UI gating helper. Hides controls only; every API call is still checked server-side. */
export const hasPermission = (perms: MyPermissions | undefined, code: string): boolean =>
  perms?.permissions.includes(code) ?? false;
