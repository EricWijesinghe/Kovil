import type { ApiClient } from "./client";

// Shape follows packages/api/openapi.yaml (MyPermissions, GET /v1/me/permissions).
export interface MyPermissions {
  roles: string[];
  permissions: string[];
}

export const createPermissionsApi = (api: ApiClient) => ({
  mine: () => api.get<MyPermissions>("/v1/me/permissions"),
});

/** UI gating helper. Hides controls only; every API call is still checked server-side. */
export const hasPermission = (perms: MyPermissions | undefined, code: string): boolean =>
  perms?.permissions.includes(code) ?? false;
