/** Pure helpers for the automatic-check refusal (S-12, S-13). No React, so unit-testable. */

export interface RejectionReason {
  /** Violation code, e.g. LABEL_MISSING, PROHIBITED_WORD, MISSING_VARIANT, MISSING_IMAGE. */
  code: string;
  /** Text after the first colon: the attribute key or the prohibited term. Empty when none. */
  detail: string;
}

/** The server detail lists every failing rule, comma separated (ProductSellerService.submit). */
export const parseRejection = (raw: string): RejectionReason[] =>
  raw
    .split(",")
    .map((part) => part.trim())
    .filter((part) => part !== "")
    .map((part) => {
      const at = part.indexOf(":");
      return at < 0 ? { code: part, detail: "" } : { code: part.slice(0, at), detail: part.slice(at + 1) };
    });

/** The registration step that fixes each violation. */
const REASON_STEP: Readonly<Record<string, string>> = {
  LABEL_MISSING: "cosmetic",
  PROHIBITED_WORD: "basics",
  MISSING_VARIANT: "options",
  MISSING_IMAGE: "photos",
};

/** Index of the step that fixes the first reason; the first reason's step wins. Falls back to 0. */
export function firstFixIndex(stepIds: readonly string[], reasons: readonly RejectionReason[]): number {
  for (const reason of reasons) {
    const index = stepIds.indexOf(REASON_STEP[reason.code] ?? "");
    if (index >= 0) return index;
  }
  return 0;
}
