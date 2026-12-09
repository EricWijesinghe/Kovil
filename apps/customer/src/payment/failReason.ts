/** Buyer-facing reason for a failed card approval. Raw PG text is never shown; unknown codes get the generic line. */
export type FailReasonKey =
  | "payment.fail.reason.limit"
  | "payment.fail.reason.expired"
  | "payment.fail.reason.password"
  | "payment.fail.reason.canceled"
  | "payment.fail.reason.declined";

// shortcut: Toss failure codes are not verified in repo docs (see toss.ts header). Only the codes below are mapped; upgrade when the Toss code table is verified.
const EXACT: Record<string, FailReasonKey> = {
  PAY_PROCESS_CANCELED: "payment.fail.reason.canceled",
  PAY_PROCESS_ABORTED: "payment.fail.reason.canceled",
  INVALID_CARD_EXPIRATION: "payment.fail.reason.expired",
  INVALID_PASSWORD: "payment.fail.reason.password",
};

export function failReasonKey(code: string | null | undefined): FailReasonKey {
  if (!code) return "payment.fail.reason.declined";
  if (code.startsWith("EXCEED_MAX_")) return "payment.fail.reason.limit";
  return EXACT[code] ?? "payment.fail.reason.declined";
}
