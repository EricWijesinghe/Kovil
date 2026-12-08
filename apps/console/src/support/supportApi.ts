import type { ApiClient } from "../api/client";

// Shapes follow docs/openapi-pending/support.yaml (AdminSupportTicket*, SupportMessage).
export const STAFF_STATUSES = ["IN_PROGRESS", "WAITING_CUSTOMER", "RESOLVED", "CLOSED"] as const;
export type StaffStatus = (typeof STAFF_STATUSES)[number];
export type SupportStatus = "OPEN" | StaffStatus;

export interface SupportTicket {
  id: string;
  source: "ORDER" | "PRODUCT" | "GENERAL";
  category: string;
  subject: string;
  status: SupportStatus;
  orderId: string | null;
  productId: string | null;
  firstResponseDueAt: string;
  resolutionDueAt: string;
  firstRespondedAt: string | null;
  resolvedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AdminSupportTicket {
  ticket: SupportTicket;
  requesterId: string;
  assigneeId: string | null;
  overdue: boolean;
}

export interface SupportMessage {
  id: string;
  authorSide: "CUSTOMER" | "STAFF";
  body: string;
  attachmentKeys: string[];
  createdAt: string;
}

export interface AdminSupportDetail {
  ticket: AdminSupportTicket;
  messages: SupportMessage[];
}

export interface QueueFilter {
  status?: SupportStatus | undefined;
  mine?: boolean | undefined;
}

/** Staff queue calls. The server enforces admin:support:read and admin:support:write. */
export const createSupportApi = (client: ApiClient) => ({
  queue: (filter: QueueFilter = {}) =>
    client.get<AdminSupportTicket[]>("/v1/admin/support/tickets", {
      status: filter.status,
      mine: filter.mine ? "true" : undefined,
    }),
  detail: (id: string) => client.get<AdminSupportDetail>(`/v1/admin/support/tickets/${id}`),
  reply: (id: string, body: string) =>
    client.send<SupportMessage>("POST", `/v1/admin/support/tickets/${id}/messages`, {
      body,
      attachmentKeys: [],
    }),
  setStatus: (id: string, status: StaffStatus) =>
    client.send<AdminSupportTicket>("PATCH", `/v1/admin/support/tickets/${id}/status`, { status }),
  assign: (id: string, assigneeId: string | null) =>
    client.send<AdminSupportTicket>("PUT", `/v1/admin/support/tickets/${id}/assignee`, { assigneeId }),
});

export type SupportApi = ReturnType<typeof createSupportApi>;
