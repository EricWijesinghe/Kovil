import type { NoticeAudience } from "../api/notices";

export const MAX_NOTICE_TITLE = 200;
export const MAX_NOTICE_BODY = 5000;

/** Translation preview chips. The server translates to en and ko only; other chips stay disabled. */
export const PREVIEW_LOCALES = [
  { code: "en", label: "English", available: true },
  { code: "vi", label: "Tiếng Việt", available: false },
  { code: "zh-Hans", label: "中文", available: false },
  { code: "ja", label: "日本語", available: false },
] as const;

export const AUDIENCE_TABS: readonly NoticeAudience[] = ["CONSUMER", "SELLER"];

export const canPublishNotice = (title: string, body: string): boolean =>
  title.trim().length > 0 &&
  title.length <= MAX_NOTICE_TITLE &&
  body.trim().length > 0 &&
  body.length <= MAX_NOTICE_BODY;
