import type { AdminUser, Me } from "../api/types";
import { CONSOLE_ROLES, isConsoleRole, mayEditUserRole, type Role } from "./policy";

/** Admin accounts are the users holding a console role (STAFF, ADMIN, DEVELOPER). */
export const isAdminAccount = (u: AdminUser): boolean => isConsoleRole(u.role);

/** Console roles `me` may move `u` to. The server re-checks every grant. */
export const grantableConsoleRoles = (me: Me, u: AdminUser): Role[] =>
  CONSOLE_ROLES.filter((r) => r !== u.role && mayEditUserRole(me.role, me.id, u, r));

/** Audit actions an admin account can show in 처리 이력. Anything else maps to the generic label. */
const LABELLED_AUDIT_ACTIONS: ReadonlySet<string> = new Set([
  "role.granted",
  "role.revoked",
  "role.replaced",
  "fee_policy.commission.changed",
  "fee_policy.payment.changed",
  "feature_flag.updated",
  "reco_weights.updated",
  "community.member.lift",
  "community.member.restrict",
  "payout.approved",
  "payout.rejected",
  "payout.completed",
  "payment.exception_refunded",
  "payment_exception.resolved",
  "payment.certificate_resend_requested",
]);

/** i18n key for an audit action code. Raw codes are never shown; unknown codes get the generic label. */
export const auditActionKey = (action: string): string =>
  `audit.action.${LABELLED_AUDIT_ACTIONS.has(action) ? action : "other"}`;
