import { apiRequest } from "./client";

/** Mirrors openapi.yaml TermsStatus. agreed is true only for the current versions. */
export interface SellerTermsStatus {
  termsVersion: string;
  feeNoticeVersion: string;
  agreed: boolean;
  agreedAt: string | null;
}

/** Mirrors openapi.yaml TermsAgreement. The versions echo the ones the seller was shown. */
export interface SellerTermsAgreement {
  termsVersion: string;
  feeNoticeVersion: string;
  termsAccepted: boolean;
  feeNoticeAccepted: boolean;
  privacyEntrustmentAccepted: boolean;
  marketingOptIn: boolean;
}

export const getSellerTerms = (token: string) => apiRequest<SellerTermsStatus>("/v1/seller/terms", { token });

export const agreeSellerTerms = (token: string, body: SellerTermsAgreement) =>
  apiRequest<SellerTermsStatus>("/v1/seller/terms/agreement", { method: "POST", token, body });
