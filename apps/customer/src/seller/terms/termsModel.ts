/** Seller terms consent on first entry after approval (prototype s-approved). Pure: no React. */

/** openapi SellerTermsConsent: the current terms version and whether the caller accepted it. */
export interface TermsConsent {
  readonly termsVersion: string;
  readonly accepted: boolean;
}

/** Fails closed: a body that does not match the contract shape yields null. */
export function parseTermsConsent(body: unknown): TermsConsent | null {
  if (typeof body !== "object" || body === null) return null;
  const record = body as Record<string, unknown>;
  if (typeof record.termsVersion !== "string" || typeof record.accepted !== "boolean") return null;
  return { termsVersion: record.termsVersion, accepted: record.accepted };
}

export const TERMS_ROWS = [
  { key: "sellerTerms", required: true },
  { key: "feeNotice", required: true },
  { key: "personalData", required: true },
  { key: "marketing", required: false },
] as const;

export type TermsRowKey = (typeof TERMS_ROWS)[number]["key"];
export type TermsChecks = Readonly<Record<TermsRowKey, boolean>>;

export const EMPTY_CHECKS: TermsChecks = { sellerTerms: false, feeNotice: false, personalData: false, marketing: false };

/** Returns a new checks object; the previous one is never mutated. */
export function toggleCheck(checks: TermsChecks, key: TermsRowKey): TermsChecks {
  return { ...checks, [key]: !checks[key] };
}

/** Optional rows never block the start button. */
export function requiredChecked(checks: TermsChecks): boolean {
  return TERMS_ROWS.every((row) => !row.required || checks[row.key]);
}

export type ConsentState =
  | { readonly status: "loading" }
  | { readonly status: "error" }
  | { readonly status: "ready"; readonly consent: TermsConsent };

export type SellerGate = "apply" | "wait" | "error" | "terms" | "open";

/** Applicants stay on the application screens; sellers accept the current terms before any other seller screen. */
export function decideSellerGate(isSeller: boolean, consent: ConsentState): SellerGate {
  if (!isSeller) return "apply";
  if (consent.status === "loading") return "wait";
  if (consent.status === "error") return "error";
  return consent.consent.accepted ? "open" : "terms";
}
