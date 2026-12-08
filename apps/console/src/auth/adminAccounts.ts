import type { AdminUser, Me } from "../api/types";
import { CONSOLE_ROLES, isConsoleRole, mayEditUserRole, type Role } from "./policy";

/** Admin accounts are the users holding a console role (STAFF, ADMIN, DEVELOPER). */
export const isAdminAccount = (u: AdminUser): boolean => isConsoleRole(u.role);

/** Console roles `me` may move `u` to. The server re-checks every grant. */
export const grantableConsoleRoles = (me: Me, u: AdminUser): Role[] =>
  CONSOLE_ROLES.filter((r) => r !== u.role && mayEditUserRole(me.role, me.id, u, r));
