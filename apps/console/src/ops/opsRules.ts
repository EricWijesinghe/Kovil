/** Server-side reason limit for moderation and seller rejection (openapi maxLength 500). */
export const REASON_MAX = 500;

/** A reason is required for hide and reject; blank or whitespace-only is not sent. */
export const canSubmitReason = (reason: string): boolean => {
  const trimmed = reason.trim();
  return trimmed.length > 0 && trimmed.length <= REASON_MAX;
};

/** Preset seller-rejection reasons; each key has `ops.apps.reasonPreset.<key>.{label,text}` in i18n. */
export const REJECT_REASON_PRESET_KEYS = ["missingDocs", "nameMismatch", "bannedCategory", "other"] as const;
