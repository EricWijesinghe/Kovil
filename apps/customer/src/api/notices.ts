import { apiRequest } from "./client";

// Shapes follow the backend notice contract (GET /v1/notices, GET /v1/notices/{id}). Body is Korean source text, rendered as-is.
export interface NoticeSummary {
  id: string;
  title: string;
  body: string;
  createdAt: string;
}

const LIST_LIMIT = 20;

/** Newest first, staff-published for consumers. */
export const listNotices = (token: string) =>
  apiRequest<NoticeSummary[]>(`/v1/notices?limit=${LIST_LIMIT}`, { token });

/** Rejects with ApiError status 404 for an unknown id. */
export const getNotice = (token: string, id: string) =>
  apiRequest<NoticeSummary>(`/v1/notices/${encodeURIComponent(id)}`, { token });
