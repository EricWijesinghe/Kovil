import type { ApplicationForm, ApplicationRequest, ApplicationStatus } from "./applicationApi";

export const BUSINESS_TYPES = ["INDIVIDUAL", "CORP"] as const;

export const APPLICATION_LIMITS = { maxName: 100, maxSalesReg: 40, maxContact: 255, maxRoad: 200 } as const;

export type ApplicationField = "businessType" | "displayName" | "regNo" | "representative" | "contact" | "road" | "postalCode";

export type ApplicationErrors = Partial<Record<ApplicationField, "required" | "tooLong" | "format">>;

const isBlank = (v: string): boolean => v.trim() === "";

/**
 * Client-side mirror of SellerDraftValidator. The regNo checksum and the rest of the contract stay on the server,
 * which still answers VALIDATION_FAILED. Returns an empty object when the draft is well-formed.
 */
export function validateApplicationDraft(d: ApplicationForm): ApplicationErrors {
  const errors: ApplicationErrors = {};
  if (!(BUSINESS_TYPES as readonly string[]).includes(d.businessType)) errors.businessType = "required";
  if (isBlank(d.displayName)) errors.displayName = "required";
  else if (d.displayName.length > APPLICATION_LIMITS.maxName) errors.displayName = "tooLong";
  if (!/^[0-9]{10}$/.test(d.regNo.replace(/-/g, ""))) errors.regNo = "format";
  if (isBlank(d.representative)) errors.representative = "required";
  if (isBlank(d.contact)) errors.contact = "required";
  else if (d.contact.length > APPLICATION_LIMITS.maxContact) errors.contact = "tooLong";
  if (isBlank(d.road)) errors.road = "required";
  if (!/^[0-9]{5}$/.test(d.postalCode)) errors.postalCode = "format";
  return errors;
}

/** Which screen an applicant sees for their application state; a missing application means the form. */
export type ApplicantView = "form" | "pending" | "rejected" | "approved";

export function applicantView(status: ApplicationStatus | null): ApplicantView {
  if (status === null) return "form";
  if (status === "APPROVED") return "approved";
  if (status === "REJECTED") return "rejected";
  return "pending";
}

/** Flat form to the nested request body. Pure, so the rules tests need no API client. */
export const toRequest = (f: ApplicationForm): ApplicationRequest => ({
  businessType: f.businessType,
  displayName: f.displayName.trim(),
  regNo: f.regNo.replace(/-/g, ""),
  salesRegNo: f.salesRegNo.trim() === "" ? null : f.salesRegNo.trim(),
  representative: f.representative.trim(),
  contact: f.contact.trim(),
  address: { road: f.road.trim(), detail: f.detail.trim() === "" ? null : f.detail.trim(), postalCode: f.postalCode },
});
