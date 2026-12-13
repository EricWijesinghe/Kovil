import { SellerApiError } from "./apiError";

/** openapi SellerTermsConsent: current terms version and whether the caller has accepted it. */
export interface SellerTermsConsent {
  readonly termsVersion: string;
  readonly accepted: boolean;
}

/** Fails closed: any body that does not match the contract shape yields null. */
export function parseSellerTermsConsent(body: unknown): SellerTermsConsent | null {
  if (typeof body !== "object" || body === null) return null;
  const record = body as Record<string, unknown>;
  if (typeof record.termsVersion !== "string" || typeof record.accepted !== "boolean") return null;
  return { termsVersion: record.termsVersion, accepted: record.accepted };
}

/** 401/403 on the consent GET means the session is no longer valid, not that the terms request failed. */
export function isAuthFailure(error: unknown): boolean {
  return error instanceof SellerApiError && (error.status === 401 || error.status === 403);
}

/** Consent query state as the shell sees it; `loading` covers both pending and not-yet-fetched. */
export type ConsentState =
  | { readonly status: "loading" }
  | { readonly status: "error" }
  | { readonly status: "ready"; readonly accepted: boolean };

export type SellerGate = "wait" | "error" | "terms" | "apply" | "open";

export interface GateInput {
  readonly access: "seller" | "applicant";
  readonly consent: ConsentState;
}

/** Applicants go to the application status page; sellers must accept terms before any other seller screen. */
export function decideSellerGate({ access, consent }: GateInput): SellerGate {
  if (access === "applicant") return "apply";
  if (consent.status === "loading") return "wait";
  if (consent.status === "error") return "error";
  return consent.accepted ? "open" : "terms";
}

export const TERMS_ROWS = [
  { key: "sellerTerms", required: true },
  { key: "feeNotice", required: true },
  { key: "personalData", required: true },
  { key: "marketing", required: false },
] as const;

export type TermsRowKey = (typeof TERMS_ROWS)[number]["key"];
export type TermsChecks = Readonly<Record<TermsRowKey, boolean>>;

export const EMPTY_CHECKS: TermsChecks = {
  sellerTerms: false,
  feeNotice: false,
  personalData: false,
  marketing: false,
};

/** Returns a new checks object; the previous one is never mutated. */
export function toggleCheck(checks: TermsChecks, key: TermsRowKey): TermsChecks {
  return { ...checks, [key]: !checks[key] };
}

/** openapi SellerTermsConsentDraft: the POST body for the consent. */
export interface SellerTermsConsentDraft {
  readonly termsVersion: string;
  readonly requiredAccepted: boolean;
  readonly marketingOptIn: boolean;
}

/** Builds the consent body from the checkboxes; the optional marketing row is sent as the seller left it. */
export function consentDraft(termsVersion: string, checks: TermsChecks): SellerTermsConsentDraft {
  return { termsVersion, requiredAccepted: requiredChecked(checks), marketingOptIn: checks.marketing };
}

/** Optional rows never block the start button. */
export function requiredChecked(checks: TermsChecks): boolean {
  return TERMS_ROWS.every((row) => !row.required || checks[row.key]);
}

/** Published seller legal text (GET /v1/legal/documents/current?audience=seller). */
export interface LegalDocument {
  readonly kind: string;
  readonly version: string;
  readonly title: string;
  readonly body: string;
}

/** Which legal_document kind a row's 보기 link opens; the fee notice is fully stated in its label. */
const ROW_DOCUMENT_KIND: Readonly<Partial<Record<TermsRowKey, string>>> = {
  sellerTerms: "SELLER_TERMS",
  personalData: "SELLER_PERSONAL_DATA",
  marketing: "SELLER_MARKETING",
};

/** The published document for a row, or null when the row has none or staff have not published it. */
export function documentForRow(docs: readonly LegalDocument[] | undefined, key: TermsRowKey): LegalDocument | null {
  const kind = ROW_DOCUMENT_KIND[key];
  if (kind === undefined || docs === undefined) return null;
  return docs.find((doc) => doc.kind === kind) ?? null;
}
