import { SellerApiError, sellerRequest } from "../api";
import type { SellerSession } from "../session";

/** Mirrors SellerDtos.ApplicationView. */
export type ApplicationStatus = "REQUESTED" | "VERIFYING" | "APPROVED" | "REJECTED";

export interface ApplicationView {
  readonly id: string;
  readonly status: ApplicationStatus;
  readonly reviewNote: string | null;
  readonly submittedAt: string;
  readonly updatedAt: string;
}

/** Flat form state. The request body nests the address (see toRequest). */
export interface ApplicationForm {
  readonly businessType: "INDIVIDUAL" | "CORP" | "";
  readonly displayName: string;
  readonly regNo: string;
  readonly salesRegNo: string;
  readonly representative: string;
  readonly contact: string;
  readonly road: string;
  readonly detail: string;
  readonly postalCode: string;
}

/** Mirrors SellerDtos.ApplicationDraft (POST /v1/seller-applications). */
export interface ApplicationRequest {
  readonly businessType: string;
  readonly displayName: string;
  readonly regNo: string;
  readonly salesRegNo: string | null;
  readonly representative: string;
  readonly contact: string;
  readonly address: { readonly road: string; readonly detail: string | null; readonly postalCode: string };
}

export const toRequest = (f: ApplicationForm): ApplicationRequest => ({
  businessType: f.businessType,
  displayName: f.displayName.trim(),
  regNo: f.regNo.replace(/-/g, ""),
  salesRegNo: f.salesRegNo.trim() === "" ? null : f.salesRegNo.trim(),
  representative: f.representative.trim(),
  contact: f.contact.trim(),
  address: { road: f.road.trim(), detail: f.detail.trim() === "" ? null : f.detail.trim(), postalCode: f.postalCode },
});

/** The applicant's own application, or null when none exists yet (the server answers 404). */
export async function getMyApplication(session: SellerSession): Promise<ApplicationView | null> {
  try {
    return await sellerRequest<ApplicationView>(session, "/v1/seller-applications/me");
  } catch (e) {
    if (e instanceof SellerApiError && e.status === 404) return null;
    throw e;
  }
}

export const submitApplication = (session: SellerSession, form: ApplicationForm): Promise<ApplicationView> =>
  sellerRequest<ApplicationView>(session, "/v1/seller-applications", { method: "POST", body: toRequest(form) });
