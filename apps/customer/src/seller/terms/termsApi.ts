import { apiRequest } from "../../api/client";
import { parseTermsConsent, type TermsConsent } from "./termsModel";

const PATH = "/v1/seller/terms/consent";

/** GET /v1/seller/terms/consent (backend PR #813). A body off the contract is an error, never "accepted". */
export async function getTermsConsent(token: string): Promise<TermsConsent> {
  const consent = parseTermsConsent(await apiRequest<unknown>(PATH, { token }));
  if (consent === null) throw new Error("INVALID_TERMS_CONSENT");
  return consent;
}

/** A stale version or requiredAccepted=false is refused with 400; repeating an accepted version is a no-op. */
export const acceptTermsConsent = (token: string, termsVersion: string) =>
  apiRequest<void>(PATH, { method: "POST", token, body: { termsVersion, requiredAccepted: true } });
