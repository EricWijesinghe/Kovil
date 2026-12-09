/** Mirrors NoticeDtos.MAX_TITLE and MAX_BODY on the server. */
export const NOTICE_TITLE_MAX = 200;
export const NOTICE_BODY_MAX = 5000;

export const isValidNotice = (title: string, body: string): boolean => {
  const t = title.trim();
  const b = body.trim();
  return t.length > 0 && t.length <= NOTICE_TITLE_MAX && b.length > 0 && b.length <= NOTICE_BODY_MAX;
};
