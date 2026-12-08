import type { StaffRole } from "../../api/sellerStaff";

export const STAFF_ROLES: readonly StaffRole[] = ["REPRESENTATIVE", "PRODUCTS", "ORDERS_CS"];

/** Mirrors rbac SellerStaffRole: settlement and staff management are representative-only. */
export const ROLE_PERMISSION_KEYS: Record<StaffRole, readonly string[]> = {
  REPRESENTATIVE: ["products", "orders", "cs", "settlement", "staff"],
  PRODUCTS: ["products"],
  ORDERS_CS: ["orders", "cs"],
};

const E164 = /^\+[1-9]\d{7,14}$/;

/** Strips spaces and dashes typed by hand; the server accepts E.164 only. */
export function normalizeInvitePhone(input: string): string {
  return input.replace(/[\s-]/g, "");
}

/** Returns an i18n key when the phone cannot be sent; null when it is usable. */
export function validateInvitePhone(input: string): "sellerStaff.errors.phoneInvalid" | null {
  return E164.test(normalizeInvitePhone(input)) ? null : "sellerStaff.errors.phoneInvalid";
}

export type StaffActionResult = { ok: true } | { ok: false; errorKey: string };

export interface StaffApi {
  invite(phone: string, role: StaffRole): Promise<unknown>;
  changeRole(id: string, role: StaffRole): Promise<unknown>;
}

/** Invite flow: validates, calls the server once, maps a failure to an i18n key. */
export async function runInvite(api: StaffApi, input: string, role: StaffRole): Promise<StaffActionResult> {
  const problem = validateInvitePhone(input);
  if (problem) return { ok: false, errorKey: problem };
  try {
    await api.invite(normalizeInvitePhone(input), role);
    return { ok: true };
  } catch {
    return { ok: false, errorKey: "sellerStaff.errors.inviteFailed" };
  }
}

/** Role change flow: no-op calls are skipped so the server sees only real changes. */
export async function runRoleChange(
  api: StaffApi,
  current: StaffRole,
  id: string,
  next: StaffRole,
): Promise<StaffActionResult> {
  if (current === next) return { ok: true };
  try {
    await api.changeRole(id, next);
    return { ok: true };
  } catch {
    return { ok: false, errorKey: "sellerStaff.errors.roleFailed" };
  }
}
