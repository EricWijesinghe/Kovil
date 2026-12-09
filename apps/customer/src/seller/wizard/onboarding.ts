import type { SellerApplicationDraft } from "./sellerApi";
import { isValidBusinessRegNo, isValidSalesRegNo, normalizeRegNo } from "./businessNo";

export type BusinessType = "INDIVIDUAL" | "CORP";
export type OnboardingStep = "business" | "bank" | "documents" | "review";
export const ONBOARDING_STEPS: OnboardingStep[] = ["business", "bank", "documents", "review"];
export type RequiredDocType = "BUSINESS_REG" | "SALES_REG";
export const REQUIRED_DOCS: RequiredDocType[] = ["BUSINESS_REG", "SALES_REG"];

export interface OnboardingDraft {
  businessType: BusinessType;
  displayName: string;
  regNo: string;
  salesRegNo: string;
  representative: string;
  contact: string;
  contactPhone: string;
  integrationSolution: string;
  road: string;
  detail: string;
  postalCode: string;
}

export type OnboardingError =
  | "displayNameRequired" | "regNoInvalid" | "salesRegNoRequired" | "salesRegNoInvalid" | "representativeRequired"
  | "contactRequired" | "contactPhoneInvalid" | "integrationSolutionTooLong" | "roadRequired" | "postalCodeInvalid"
  | "documentsRequired" | "bankRequired";

export const emptyOnboarding: OnboardingDraft = {
  businessType: "INDIVIDUAL", displayName: "", regNo: "", salesRegNo: "", representative: "", contact: "",
  contactPhone: "", integrationSolution: "", road: "", detail: "", postalCode: "",
};

const MAX_NAME = 100; // contract: SellerApplicationDraft.displayName maxLength
const MAX_CONTACT = 255;
const MAX_ADDR = 200;
const MAX_INTEGRATION = 100; // contract: SellerApplicationDraft.integrationSolution maxLength
const PHONE_RE = /^\+?[0-9][0-9 -]{6,19}$/; // mirrors SellerApplicationDraft.contactPhone pattern

/** Returns i18n-ready codes (seller.onboarding.error.<code>); empty array means valid. */
export function validateOnboarding(d: OnboardingDraft): OnboardingError[] {
  const errors: OnboardingError[] = [];
  const name = d.displayName.trim();
  if (!name || name.length > MAX_NAME) errors.push("displayNameRequired");
  if (!isValidBusinessRegNo(d.regNo)) errors.push("regNoInvalid");
  if (!d.salesRegNo.trim()) errors.push("salesRegNoRequired");
  else if (!isValidSalesRegNo(d.salesRegNo)) errors.push("salesRegNoInvalid");
  if (!d.representative.trim() || d.representative.trim().length > MAX_NAME) errors.push("representativeRequired");
  if (!d.contact.trim() || d.contact.trim().length > MAX_CONTACT) errors.push("contactRequired");
  if (!PHONE_RE.test(d.contactPhone.trim())) errors.push("contactPhoneInvalid");
  if (d.integrationSolution.trim().length > MAX_INTEGRATION) errors.push("integrationSolutionTooLong");
  if (!d.road.trim() || d.road.trim().length > MAX_ADDR) errors.push("roadRequired");
  if (!/^\d{5}$/.test(d.postalCode.trim())) errors.push("postalCodeInvalid");
  return errors;
}

/** Maps the draft onto the contract body. Optional fields are omitted when empty (additionalProperties: false). */
export function toApplicationBody(d: OnboardingDraft): SellerApplicationDraft {
  const detail = d.detail.trim();
  const solution = d.integrationSolution.trim();
  return {
    businessType: d.businessType,
    displayName: d.displayName.trim(),
    regNo: normalizeRegNo(d.regNo),
    salesRegNo: d.salesRegNo.trim(),
    representative: d.representative.trim(),
    contact: d.contact.trim(),
    contactPhone: d.contactPhone.trim(),
    ...(solution ? { integrationSolution: solution } : {}),
    address: {
      road: d.road.trim(),
      postalCode: d.postalCode.trim(),
      ...(detail ? { detail } : {}),
    },
  };
}

/** Both registration certificates must be uploaded before the documents step can finish. */
export function documentsComplete(done: Partial<Record<RequiredDocType, boolean>>): boolean {
  return REQUIRED_DOCS.every((doc) => done[doc] === true);
}

/** Next step, or the same step at the end. */
export function nextOnboardingStep(step: OnboardingStep): OnboardingStep {
  const i = ONBOARDING_STEPS.indexOf(step);
  return ONBOARDING_STEPS[Math.min(i + 1, ONBOARDING_STEPS.length - 1)] ?? step;
}

export function prevOnboardingStep(step: OnboardingStep): OnboardingStep {
  const i = ONBOARDING_STEPS.indexOf(step);
  return ONBOARDING_STEPS[Math.max(i - 1, 0)] ?? step;
}
