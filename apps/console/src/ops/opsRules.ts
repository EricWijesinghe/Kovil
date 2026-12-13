/** Server-side reason limit for moderation and seller rejection (openapi maxLength 500). */
export const REASON_MAX = 500;

/** A reason is required for hide and reject; blank or whitespace-only is not sent. */
export const canSubmitReason = (reason: string): boolean => {
  const trimmed = reason.trim();
  return trimmed.length > 0 && trimmed.length <= REASON_MAX;
};

/** Preset seller-rejection reasons; each key has `ops.apps.reasonPreset.<key>.{label,text}` in i18n. */
export const REJECT_REASON_PRESET_KEYS = ["missingDocs", "nameMismatch", "bannedCategory", "other"] as const;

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

/** One slot's review state in the application detail; MISSING means nothing was uploaded for it. */
export interface ApplicationDocState {
  status: "UPLOADED" | "REJECTED" | "MISSING";
  reason: string | null;
}

interface ApplicationDocLike {
  readonly docType: string;
  readonly status: string;
  readonly reason: string | null;
}

/** Looks up a document slot in the application's per-document review list (A-02). */
export const applicationDocState = (
  documents: readonly ApplicationDocLike[] | undefined,
  docType: string,
): ApplicationDocState => {
  const doc = documents?.find((d) => d.docType === docType);
  if (!doc) return { status: "MISSING", reason: null };
  return doc.status === "REJECTED" ? { status: "REJECTED", reason: doc.reason } : { status: "UPLOADED", reason: null };
};

/** Only an uploaded, not yet rejected document can be rejected; the server answers 404 for a missing one. */
export const canRejectDocument = (state: ApplicationDocState): boolean => state.status === "UPLOADED";
