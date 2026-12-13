// Pure form rules mirroring the console and the server limits. The server stays the authority.
export const REASON_MAX = 500;
/** Backend points adjustment reason column. */
export const POINTS_REASON_MAX = 200;
/** Reveal note cap: the coded label and ": " are prefixed, and the whole must fit REASON_MAX. */
export const REVEAL_LABEL_ROOM = 60;
export const REVEAL_NOTE_MAX = REASON_MAX - REVEAL_LABEL_ROOM;
export const revealReason = (label: string, note: string): string => {
  const trimmed = note.trim();
  return (trimmed ? `${label}: ${trimmed}` : label).slice(0, REASON_MAX);
};
export const ADMIN_REPLY_MAX = 2000;
export const NOTICE_TITLE_MAX = 120;
export const NOTICE_BODY_MAX = 5000;

/** Free-text decisions must carry a non-blank reason within the limit (audit trail). */
export const validReason = (value: string, max = REASON_MAX): boolean => {
  const text = value.trim();
  return text.length > 0 && text.length <= max;
};

/** Whole positive number, digits only (won or points). Null when invalid. */
export const parsePositiveInt = (raw: string): number | null => {
  const trimmed = raw.trim().replaceAll(",", "");
  if (!/^\d{1,12}$/.test(trimmed)) return null;
  const value = Number(trimmed);
  return value > 0 ? value : null;
};

/** A discretionary refund may not exceed the claim's refundable amount when the server sent one. */
export const validRefund = (raw: string, reason: string, maxKrw: number | null): boolean => {
  const amount = parsePositiveInt(raw);
  return amount !== null && (maxKrw === null || amount <= maxKrw) && validReason(reason);
};

/** Product deletion needs a coded reason; OTHER also needs a memo (server answers 400 otherwise). */
export const validTakedown = (reason: string, memo: string): boolean =>
  reason !== "" && (reason !== "OTHER" || validReason(memo));

export const validReply = (draft: string): boolean => validReason(draft, ADMIN_REPLY_MAX);

export const validNotice = (title: string, body: string): boolean =>
  validReason(title, NOTICE_TITLE_MAX) && validReason(body, NOTICE_BODY_MAX);

/** Member search needs two characters so a single letter cannot page through every member. */
export const validSearch = (q: string): boolean => q.trim().length >= 2;

/** Order and tracking searches: the server rejects shorter than 4 characters. */
export const ORDER_SEARCH_MIN = 4;
export const validOrderSearch = (q: string): boolean => q.trim().length >= ORDER_SEARCH_MIN;

/** Order numbers look like KV-YYYYMMDD-NNNNNN (OrderRepository.nextOrderNo); anything else is a tracking number. */
export const orderSearchParams = (q: string): { orderNo: string } | { trackingNo: string } => {
  const v = q.trim();
  return /^KV-\d{8}-\d+$/i.test(v) ? { orderNo: v.toUpperCase() } : { trackingNo: v.replace(/[\s-]/g, "") };
};
