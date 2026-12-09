import { apiRequest } from "../api/client";

// Shapes follow docs/openapi-pending/support.yaml (SupportTicket*, SupportMessage).
export type SupportSource = "ORDER" | "PRODUCT" | "GENERAL";
export type SupportCategory =
  | "ORDER" | "DELIVERY" | "RETURN_EXCHANGE" | "PAYMENT" | "PRODUCT" | "ACCOUNT" | "OTHER" | "SELLER_NO_RESPONSE";
export type SupportStatus = "OPEN" | "IN_PROGRESS" | "WAITING_CUSTOMER" | "RESOLVED" | "CLOSED";

export interface TicketSummary {
  id: string;
  source: SupportSource;
  category: SupportCategory;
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

export interface MessageView {
  id: string;
  authorSide: "CUSTOMER" | "STAFF";
  body: string;
  attachmentKeys: string[];
  createdAt: string;
}

export interface TicketDetail {
  ticket: TicketSummary;
  messages: MessageView[];
}

export interface OpenTicketRequest {
  source: SupportSource;
  category: SupportCategory;
  subject: string;
  body: string;
  orderId?: string | undefined;
  productId?: string | undefined;
  attachmentKeys?: string[] | undefined;
}

const auth = (token: string) => ({ token });

export const listTickets = (token: string) =>
  apiRequest<TicketSummary[]>("/v1/support/tickets", auth(token));

export const getTicket = (token: string, id: string) =>
  apiRequest<TicketDetail>(`/v1/support/tickets/${encodeURIComponent(id)}`, auth(token));

export const openTicket = (token: string, body: OpenTicketRequest) =>
  apiRequest<TicketDetail>("/v1/support/tickets", { ...auth(token), method: "POST", body });

export const replyTicket = (token: string, id: string, body: string, attachmentKeys: string[] = []) =>
  apiRequest<MessageView>(`/v1/support/tickets/${encodeURIComponent(id)}/messages`, {
    ...auth(token),
    method: "POST",
    body: { body, attachmentKeys },
  });
