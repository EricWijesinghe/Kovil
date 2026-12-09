import type { SellerApplicationEntries } from "../../api/sellerMoney";
import type { SellerApplicationDraft } from "./sellerApi";
import { isValidBusinessRegNo, isValidSalesRegNo, normalizeRegNo } from "./businessNo";

export type BusinessType = "INDIVIDUAL" | "CORP";
export type OnboardingStep = "business" | "bank" | "documents" | "review";
export const ONBOARDING_STEPS: OnboardingStep[] = ["business", "bank", "documents", "review"];

export interface OnboardingDraft {
  businessType: BusinessType;
  displayName: string;
  regNo: string;
  salesRegNo: string;
  representative: string;
  contact: string;
  road: string;
  detail: string;
  postalCode: string;
}

export type OnboardingError =
  | "displayNameRequired" | "regNoInvalid" | "salesRegNoInvalid" | "representativeRequired"
  | "contactRequired" | "roadRequired" | "postalCodeInvalid";

export const emptyOnboarding: OnboardingDraft = {
  businessType: "INDIVIDUAL", displayName: "", regNo: "", salesRegNo: "",
  representative: "", contact: "", road: "", detail: "", postalCode: "",
};

const MAX_NAME = 100; // contract: SellerApplicationDraft.displayName maxLength
const MAX_CONTACT = 255;
const MAX_ADDR = 200;

/** Returns i18n-ready codes (seller.onboarding.error.<code>); empty array means valid. */
export function validateOnboarding(d: OnboardingDraft): OnboardingError[] {
  const errors: OnboardingError[] = [];
  const name = d.displayName.trim();
  if (!name || name.length > MAX_NAME) errors.push("displayNameRequired");
  if (!isValidBusinessRegNo(d.regNo)) errors.push("regNoInvalid");
  if (!isValidSalesRegNo(d.salesRegNo)) errors.push("salesRegNoInvalid");
  if (!d.representative.trim() || d.representative.trim().length > MAX_NAME) errors.push("representativeRequired");
  if (!d.contact.trim() || d.contact.trim().length > MAX_CONTACT) errors.push("contactRequired");
  if (!d.road.trim() || d.road.trim().length > MAX_ADDR) errors.push("roadRequired");
  if (!/^\d{5}$/.test(d.postalCode.trim())) errors.push("postalCodeInvalid");
  return errors;
}

/** Maps the draft onto the contract body. Optional fields are omitted when empty (additionalProperties: false). */
export function toApplicationBody(d: OnboardingDraft): SellerApplicationDraft {
  const salesRegNo = d.salesRegNo.trim();
  const detail = d.detail.trim();
  return {
    businessType: d.businessType,
    displayName: d.displayName.trim(),
    regNo: normalizeRegNo(d.regNo),
    ...(salesRegNo ? { salesRegNo } : {}),
    representative: d.representative.trim(),
    contact: d.contact.trim(),
    address: {
      road: d.road.trim(),
      postalCode: d.postalCode.trim(),
      ...(detail ? { detail } : {}),
    },
  };
}

/** Prefill for a rejected application: the applicant's own entries, so only the flagged items change (S-02). */
export function draftFromApplication(a: SellerApplicationEntries): OnboardingDraft {
  return {
    businessType: a.businessType,
    displayName: a.displayName,
    regNo: a.regNo,
    salesRegNo: a.salesRegNo ?? "",
    representative: a.representative,
    contact: a.contact,
    road: a.address.road,
    detail: a.address.detail ?? "",
    postalCode: a.address.postalCode,
  };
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
