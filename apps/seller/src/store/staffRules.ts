import type { MyAccess, StaffRole } from "./storeApi";

export type Capability = "products" | "orders" | "cs" | "settlement" | "staff";

/** Mirrors rbac/SellerStaffRole: which capabilities each role carries. Settlement and staff are representative-only. */
const CAPABILITIES: Readonly<Record<StaffRole, readonly Capability[]>> = {
  REPRESENTATIVE: ["products", "orders", "cs", "settlement", "staff"],
  PRODUCTS: ["products"],
  ORDERS_CS: ["orders", "cs"],
};

export const STAFF_ROLES: readonly StaffRole[] = ["REPRESENTATIVE", "PRODUCTS", "ORDERS_CS"];

/** Unknown or NONE roles carry no capabilities, so the UI fails closed. */
export const capabilitiesOf = (role: string): readonly Capability[] => (CAPABILITIES as Record<string, readonly Capability[] | undefined>)[role] ?? [];

/** Only the representative manages staff; the server enforces the same rule. */
export const canManageStaff = (access: MyAccess): boolean => access.role === "REPRESENTATIVE";

/** Settlement and account data are visible to the representative only. */
export const canViewSettlement = (access: MyAccess): boolean => capabilitiesOf(access.role).includes("settlement");

const MOBILE = /^01[0-9]{8,9}$/;

export interface InviteErrors {
  readonly phone?: "phone";
  readonly role?: "role";
}

/** Phone is a Korean mobile after stripping spaces and hyphens; role must be a known role. */
export function validateInvite(phone: string, role: string): InviteErrors {
  const digits = phone.replace(/[\s-]/g, "");
  const errors: { phone?: "phone"; role?: "role" } = {};
  if (!MOBILE.test(digits)) errors.phone = "phone";
  if (!STAFF_ROLES.includes(role as StaffRole)) errors.role = "role";
  return errors;
}
