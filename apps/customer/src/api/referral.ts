import { apiRequest } from "./client";

// Shapes follow docs/openapi-pending/referral.yaml (SummaryView, ClaimRequest, ClaimResult).
export interface ReferralSummary {
  code: string;
  /** Relative to the storefront origin, e.g. /signup?ref=ABCD2345. */
  path: string;
  rewardedCount: number;
  earnedPoints: number;
}

export interface ReferralClaimResult {
  welcomePackIssued: boolean;
  referralApplied: boolean;
}

export const getMyReferral = (token: string) =>
  apiRequest<ReferralSummary>("/v1/me/referral", { token });

/** Accepts a bare code or a full share link; the server extracts the code. */
export const claimReferral = (token: string, code: string) =>
  apiRequest<ReferralClaimResult>("/v1/me/referral/claim", { method: "POST", token, body: { code } });
