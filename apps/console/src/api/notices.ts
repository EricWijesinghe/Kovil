import type { ApiClient } from "./client";

// Contract: backend NoticeAdminController (/v1/admin/notices, content:publish).
export type NoticeAudience = "CONSUMER" | "SELLER";

export interface NoticeView {
  id: string;
  audience: NoticeAudience;
  title: string;
  inboxCopy: boolean;
  createdAt: string;
}

export interface NoticeDraft {
  audience: NoticeAudience;
  title: string;
  body: string;
  inboxCopy: boolean;
}

export interface TranslationPreview {
  text: string;
  fallback: boolean;
}

export const createNoticeApi = (api: ApiClient) => ({
  list: (audience: NoticeAudience) => api.get<NoticeView[]>("/v1/admin/notices", { audience, limit: "5" }),
  publish: (draft: NoticeDraft) => api.send<{ id: string }>("POST", "/v1/admin/notices", draft),
  preview: (text: string, locale: string) =>
    api.send<TranslationPreview>("POST", "/v1/admin/notices/translation-preview", { text, locale }),
});
