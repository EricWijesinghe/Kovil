import type { AdminUser, Me } from "../api/types";
import { isConsoleRole, mayEditUserRole, type Role } from "./policy";

/** Admin accounts are the users holding a console role (STAFF, ADMIN, DEVELOPER). */
export const isAdminAccount = (u: AdminUser): boolean => isConsoleRole(u.role);

/** DEVELOPER and ADMIN (총괄) may add admin and staff accounts (spec default 7); the server re-checks. */
export const canAddAdmins = (role: Role): boolean => role === "DEVELOPER" || role === "ADMIN";

export type StaffPreset = "REVIEW" | "CS";

/** One grant an account can be moved to: a role, plus a preset when the role is STAFF. */
export interface RoleOption {
  role: Role;
  preset: StaffPreset | null;
}

/** Every grant the console offers. 검수 and CS are presets on STAFF; 재무 is the FINANCE role. */
const GRANT_OPTIONS: readonly RoleOption[] = [
  { role: "STAFF", preset: "REVIEW" },
  { role: "STAFF", preset: "CS" },
  { role: "FINANCE", preset: null },
  { role: "ADMIN", preset: null },
  { role: "DEVELOPER", preset: null },
];

export const optionKey = (o: RoleOption): string => (o.preset ? `${o.role}:${o.preset}` : o.role);

/** The grant `u` holds now, for disabling the current option. */
const isCurrent = (u: AdminUser, o: RoleOption): boolean =>
  u.role === o.role && (o.role !== "STAFF" || (u.staffPreset ?? null) === o.preset);

/** Grants `me` may move `u` to. The server re-checks every grant (RoleGuard). */
export const grantableRoleOptions = (me: Me, u: AdminUser): RoleOption[] =>
  GRANT_OPTIONS.filter((o) => !isCurrent(u, o) && mayEditUserRole(me.role, me.id, u, o.role));

/** i18n key for the account's current grant: staff presets show as 검수 / CS, others as the role. */
export const accountRoleLabelKey = (u: AdminUser): string =>
  u.role === "STAFF" && u.staffPreset ? `adminAccounts.preset.${u.staffPreset}` : `roles.${u.role}`;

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
