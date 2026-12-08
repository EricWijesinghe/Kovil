import { atLeast, SCREEN_MIN_ROLE, type Role, type ScreenKey } from "./policy";
import { hasPermission, type MyPermissions } from "../api/permissions";

/** Screens that also need a granted code from /v1/me/permissions (role alone is not enough). */
export const SCREEN_PERMISSION: Partial<Record<ScreenKey, string>> = { flags: "flag:read" };

/**
 * UX guard for a route: role floor from SCREEN_MIN_ROLE, plus the screen's permission code when it has one.
 * Unknown permissions (`undefined`) fail closed. The server still enforces every call.
 */
export const screenAllowed = (key: ScreenKey, role: Role, perms: MyPermissions | undefined): boolean => {
  if (!atLeast(role, SCREEN_MIN_ROLE[key])) return false;
  const code = SCREEN_PERMISSION[key];
  return code === undefined || hasPermission(perms, code);
};
