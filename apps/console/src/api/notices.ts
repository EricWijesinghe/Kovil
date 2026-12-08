import type { ApiClient } from "./client";

export type NoticeAudience = "CONSUMER" | "SELLER";

/** Mirrors NoticeDtos.NoticeView. English fields are set for consumer notices only. */
export interface NoticeView {
  id: string;
  audience: NoticeAudience;
  titleKo: string;
  bodyKo: string;
  titleEn: string | null;
  bodyEn: string | null;
  createdAt: string;
}

/** Staff notice console (A-23). The server enforces notice:admin:read and notice:admin:write. */
export const createNoticeApi = (client: ApiClient) => ({
  recent: () => client.get<NoticeView[]>("/v1/admin/notices"),
  publish: (audience: NoticeAudience, titleKo: string, bodyKo: string) =>
    client.send<NoticeView>("POST", "/v1/admin/notices", { audience, titleKo, bodyKo }),
});
