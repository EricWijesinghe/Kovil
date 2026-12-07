import { apiRequest } from "./client";

// Shapes follow docs/openapi-pending/flags-perms.yaml (MyPermissions).
export interface MyPermissions {
  roles: string[];
  permissions: string[];
}

export const getMyPermissions = (token: string) => apiRequest<MyPermissions>("/v1/me/permissions", { token });

/** UI gating only; the server enforces every permission on every call. */
export const hasPermission = (perms: MyPermissions | undefined, code: string): boolean =>
  perms?.permissions.includes(code) ?? false;
