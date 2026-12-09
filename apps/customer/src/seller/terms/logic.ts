import type { SellerTermsAgreement, SellerTermsStatus } from "../../api/sellerTerms";

export type ClauseKey = "terms" | "fee" | "privacy" | "promo";

/** Required clauses come first; the marketing clause is optional and defaults to off. */
export const TERMS_CLAUSES: readonly { key: ClauseKey; required: boolean }[] = [
  { key: "terms", required: true },
  { key: "fee", required: true },
  { key: "privacy", required: true },
  { key: "promo", required: false },
];

export type ClauseState = Record<ClauseKey, boolean>;

export const NO_CLAUSES: ClauseState = { terms: false, fee: false, privacy: false, promo: false };

/** The agree button stays disabled until every required clause is ticked. */
export function canAgree(state: ClauseState): boolean {
  return TERMS_CLAUSES.every((c) => !c.required || state[c.key]);
}

/** Builds the request from the status the server returned, so the echoed versions are the shown ones. */
export function toAgreement(status: SellerTermsStatus, state: ClauseState): SellerTermsAgreement {
  return {
    termsVersion: status.termsVersion,
    feeNoticeVersion: status.feeNoticeVersion,
    termsAccepted: state.terms,
    feeNoticeAccepted: state.fee,
    privacyEntrustmentAccepted: state.privacy,
    marketingOptIn: state.promo,
  };
}
