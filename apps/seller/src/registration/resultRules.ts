import { SellerApiError } from "../apiError";
import { shortId } from "../orderRules";

/** One failing automatic-check rule (S-12, S-13): LABEL_MISSING, PROHIBITED_WORD, MISSING_VARIANT, MISSING_IMAGE. */
export interface RejectionReason {
  readonly code: string;
  /** Text after the first colon: the attribute key or the prohibited term. Empty when none. */
  readonly detail: string;
}

/** The problem detail lists every failing rule, comma separated (ProductSellerService.submit). */
export function parseRejection(raw: string): readonly RejectionReason[] {
  return raw
    .split(",")
    .map((part) => part.trim())
    .filter((part) => part !== "")
    .map((part) => {
      const at = part.indexOf(":");
      return at < 0 ? { code: part, detail: "" } : { code: part.slice(0, at), detail: part.slice(at + 1) };
    });
}

/** Reasons when the submit was refused by the automatic check, otherwise null (other errors are not a check result). */
export function rejectionFrom(error: unknown): readonly RejectionReason[] | null {
  if (!(error instanceof SellerApiError) || error.code !== "AUTO_CHECK_FAILED") return null;
  const reasons = parseRejection(error.detail);
  return reasons.length > 0 ? reasons : [{ code: "OTHER", detail: "" }];
}

/** Registration step (1-6) that fixes each violation. Unknown codes go to basic info. */
const REASON_STEP: Readonly<Record<string, number>> = {
  PROHIBITED_WORD: 1,
  MISSING_VARIANT: 2,
  LABEL_MISSING: 3,
  MISSING_IMAGE: 4,
};

/** The step the first reason points at; that is where the single fix button goes. */
export function fixStep(reasons: readonly RejectionReason[]): number {
  return REASON_STEP[reasons[0]?.code ?? ""] ?? 1;
}

/** i18n suffix under registration.result.reason.* for a reason; unknown codes use the generic line. */
export function reasonKey(reason: RejectionReason): string {
  return reason.code in REASON_STEP ? reason.code : "OTHER";
}

/** Result of the final submit, kept in the registration context for the s-reg-done screen. */
export type RegOutcome =
  | { readonly kind: "live"; readonly productId: string; readonly title: string }
  | { readonly kind: "rejected"; readonly reasons: readonly RejectionReason[] };

/** Short product number under the title (prototype s-reg-done "P-…"), same tail the order screens show. */
export function shortProductNo(productId: string): string {
  return `P-${shortId(productId).toUpperCase()}`;
}
