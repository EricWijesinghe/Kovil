import { apiRequest } from "../api/client";
import type { InboxPage } from "./inboxModel";

const PAGE_SIZE = 20;
const auth = (token: string) => ({ token });

export const listInbox = (token: string, before?: string) =>
  apiRequest<InboxPage>(
    `/v1/me/inbox?limit=${PAGE_SIZE}${before ? `&before=${encodeURIComponent(before)}` : ""}`,
    auth(token),
  );

export const getUnreadCount = (token: string) =>
  apiRequest<{ count: number }>("/v1/me/inbox/unread-count", auth(token));

/** 204 on success. A 404 means the item is not the caller's. */
export const markInboxRead = (token: string, id: string) =>
  apiRequest<void>(`/v1/me/inbox/${encodeURIComponent(id)}/read`, { ...auth(token), method: "POST" });

export const markAllInboxRead = (token: string) =>
  apiRequest<{ updated: number }>("/v1/me/inbox/read-all", { ...auth(token), method: "POST" });
