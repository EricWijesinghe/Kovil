/** Server-side reason limit for moderation and seller rejection (openapi maxLength 500). */
export const REASON_MAX = 500;

/** A reason is required for hide and reject; blank or whitespace-only is not sent. */
export const canSubmitReason = (reason: string): boolean => {
  const trimmed = reason.trim();
  return trimmed.length > 0 && trimmed.length <= REASON_MAX;
};

/** Preset seller-rejection reasons; each key has `ops.apps.reasonPreset.<key>.{label,text}` in i18n. */
export const REJECT_REASON_PRESET_KEYS = ["missingDocs", "nameMismatch", "bannedCategory", "other"] as const;

/** Onboarding checks staff tick before approving; each key has `ops.apps.check.<key>` in i18n. */
export const REVIEW_CHECKLIST_KEYS = [
  "docsComplete",
  "nameMatches",
  "bizNoMatches",
  "accountHolderMatches",
  "categoryAllowed",
] as const;

export type ReviewCheck = (typeof REVIEW_CHECKLIST_KEYS)[number];

/** Approval stays disabled until every onboarding check is ticked. */
export const canApprove = (checked: ReadonlySet<ReviewCheck>): boolean =>
  REVIEW_CHECKLIST_KEYS.every((key) => checked.has(key));

/** KYC document links render only as https URLs; anything else (javascript:, data:, http:) is refused. */
export const safeDocumentUrl = (url: string): string | null => {
  try {
    return new URL(url).protocol === "https:" ? url : null;
  } catch {
    return null;
  }
};

/** Milliseconds until a presigned document link expires; 0 when expired or unreadable. */
export const documentLinkMsLeft = (expiresAt: string, now: number): number => {
  const at = Date.parse(expiresAt);
  return Number.isNaN(at) ? 0 : Math.max(0, at - now);
};
