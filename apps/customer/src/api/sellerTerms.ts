import { apiRequest } from "./client";

/** Contract: /v1/seller/terms (seller SellerTermsController). Agreeing must name the current versions. */
export interface SellerTermsStatus {
  termsVersion: string;
  feeNoticeVersion: string;
  agreed: boolean;
}

export const getSellerTerms = (token: string) => apiRequest<SellerTermsStatus>("/v1/seller/terms", { token });

export const agreeSellerTerms = (
  token: string,
  versions: Pick<SellerTermsStatus, "termsVersion" | "feeNoticeVersion">,
) =>
  apiRequest<void>("/v1/seller/terms/agreements", {
    method: "POST",
    token,
    body: { termsVersion: versions.termsVersion, feeNoticeVersion: versions.feeNoticeVersion },
  });
