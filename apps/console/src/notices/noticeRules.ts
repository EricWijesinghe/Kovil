export const MAX_NOTICE_TITLE = 120;
export const MAX_NOTICE_BODY = 2000;

export type NoticeError = "title" | "body";

/** Notice text must be non-blank and inside the server limits. Korean is the source language. */
export const validateNotice = (title: string, body: string): { ok: true; title: string; body: string } | { ok: false; error: NoticeError } => {
  const t = title.trim();
  const b = body.trim();
  if (t.length === 0 || t.length > MAX_NOTICE_TITLE) return { ok: false, error: "title" };
  if (b.length === 0 || b.length > MAX_NOTICE_BODY) return { ok: false, error: "body" };
  return { ok: true, title: t, body: b };
};
