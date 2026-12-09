import type { ApiClient } from "./client";

export type NoticeAudience = "CONSUMER" | "SELLER";

export interface NoticeView {
  id: string;
  audience: NoticeAudience;
  title: string;
  body: string;
  inApp: boolean;
  publishedAt: string;
}

export interface NewNotice {
  audience: NoticeAudience;
  title: string;
  body: string;
  inApp: boolean;
}

/** Notices. Publishing is immediate; the server fans out to the inbox and, for sellers, AlimTalk. */
export const createNoticeApi = (client: ApiClient) => ({
  list: (audience: NoticeAudience) => client.get<NoticeView[]>("/v1/admin/notices", { audience }),
  publish: (notice: NewNotice) => client.send<{ id: string }>("POST", "/v1/admin/notices", notice),
  translatePreview: (text: string, locale: string) =>
    client.send<{ text: string }>("POST", "/v1/admin/notices/translate-preview", { text, locale }),
});

export type NoticeApi = ReturnType<typeof createNoticeApi>;
