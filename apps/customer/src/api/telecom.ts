import { apiRequest } from "./client";

// Shapes follow docs/openapi-pending/telecom.yaml (ListingView, Applicant, OrderView).
export type TelecomArcStatus = "HOLDER" | "APPLYING" | "NONE";
export type TelecomProductKind = "USIM" | "ESIM";
export type TelecomOrderStatus = "PENDING" | "HANDED_OFF" | "ACTIVATED" | "FAILED" | "CANCELLED";

export interface TelecomApplicant {
  visaType: string;
  stayDays: number;
  arcStatus: TelecomArcStatus;
}

export interface TelecomListing {
  id: string;
  partnerCode: string;
  partnerName: string;
  sku: string;
  productKind: TelecomProductKind;
  /** Always PARTNER: the partner fulfils, KOVIL holds no stock. */
  fulfillment: "PARTNER";
  title: string;
  dataMb: number | null;
  validityDays: number;
  priceKrw: number;
  activationMinutes: number;
  /** Null when the list was fetched without an applicant. */
  eligible: boolean | null;
  ineligibleReasons: string[] | null;
}

export interface TelecomOrder {
  id: string;
  listingId: string;
  status: TelecomOrderStatus;
  priceKrw: number;
  partnerRef: string | null;
  createdAt: string;
}

export function listTelecom(token: string, applicant?: TelecomApplicant) {
  const query = applicant
    ? `?${new URLSearchParams({
        visaType: applicant.visaType,
        stayDays: String(applicant.stayDays),
        arcStatus: applicant.arcStatus,
      }).toString()}`
    : "";
  return apiRequest<TelecomListing[]>(`/v1/telecom/listings${query}`, { token });
}

export function placeTelecomOrder(token: string, listingId: string, applicant: TelecomApplicant) {
  return apiRequest<TelecomOrder>("/v1/telecom/orders", {
    method: "POST",
    token,
    body: { listingId, applicant },
  });
}
