import type { ApiClient } from "./client";

// Contract: openapi.yaml /v1/admin/content/pages*. List returns a bare array (no cursor) filtered by status only.
export type ContentKind = "blog" | "news" | "landing";
export type ContentStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";
export type BodyBlock =
  | { type: "heading" | "paragraph"; text: string }
  | { type: "image"; src: string; alt: string }
  | { type: "link"; href: string; label: string };

export interface PageRequest {
  kind: ContentKind;
  slug: string;
  title: Record<string, string>;
  body: Record<string, BodyBlock[]>;
  seoMeta?: { title?: string; description?: string };
  publishAt?: string;
}

export interface PageItem extends PageRequest {
  id: string;
  status: ContentStatus;
}

export const createCmsAdminApi = (api: ApiClient) => ({
  pages: (status: ContentStatus) => api.get<PageItem[]>("/v1/admin/content/pages", { status, limit: "50" }),
  page: (id: string) => api.get<PageItem>(`/v1/admin/content/pages/${id}`),
  createPage: (body: PageRequest) => api.send<{ id: string }>("POST", "/v1/admin/content/pages", body),
  updatePage: (id: string, body: PageRequest) => api.send<void>("PUT", `/v1/admin/content/pages/${id}`, body),
  setPageStatus: (id: string, status: ContentStatus) => api.send<void>("PUT", `/v1/admin/content/pages/${id}/status`, { status }),
});

export type CmsAdminApi = ReturnType<typeof createCmsAdminApi>;
