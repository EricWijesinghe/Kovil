import { apiRequest } from "./client";

/** Contract: /v1/seller/staff (rbac SellerStaffController). Roles are per seller, not global. */
export type StaffRole = "REPRESENTATIVE" | "PRODUCTS" | "ORDERS_CS";

export interface StaffMember {
  id: string;
  role: StaffRole;
  displayName: string | null;
  phone: string;
}

export const listStaff = (token: string) => apiRequest<StaffMember[]>("/v1/seller/staff", { token });

export const inviteStaff = (token: string, phone: string, role: StaffRole) =>
  apiRequest<{ id: string }>("/v1/seller/staff", { method: "POST", token, body: { phone, role } });

export const changeStaffRole = (token: string, id: string, role: StaffRole) =>
  apiRequest<void>(`/v1/seller/staff/${encodeURIComponent(id)}`, { method: "PATCH", token, body: { role } });

export const removeStaff = (token: string, id: string) =>
  apiRequest<void>(`/v1/seller/staff/${encodeURIComponent(id)}`, { method: "DELETE", token });
