import type { ApiClient } from "./client";

export type NoticeAudience = "CONSUMER" | "SELLER";

/** Admin list row: Korean original plus the English translation when one was stored (A-23). */
export interface NoticeView {
  id: string;
  audience: NoticeAudience;
  titleKo: string;
  bodyKo: string;
  titleEn: string | null;
  bodyEn: string | null;
  publishedAt: string;
}

export interface NoticeDraft {
  audience: NoticeAudience;
  title: string;
  body: string;
}

export interface TranslationPreview {
  title: string;
  body: string;
  translated: boolean;
}

export const createNoticeApi = (client: ApiClient) => ({
  list: (audience?: NoticeAudience) => client.get<NoticeView[]>("/v1/admin/notices", audience ? { audience } : {}),
  publish: (draft: NoticeDraft) => client.send<{ id: string }>("POST", "/v1/admin/notices", draft),
  previewTranslation: (title: string, body: string) =>
    client.send<TranslationPreview>("POST", "/v1/admin/notices/translation-preview", { title, body }),
});

export type NoticeApi = ReturnType<typeof createNoticeApi>;
