import type { ApiClient } from "./client";
import type { Page } from "./types";

export interface LookupOrder {
  id: string;
  status: string;
  totalKrw: number;
  placedAt: string;
}

export interface LookupTicket {
  id: string;
  subject: string;
  status: string;
  updatedAt: string;
}

export interface LookupConsent {
  purpose: string;
  granted: boolean;
  recordedAt: string;
}

/** Support view. PII fields are masked unless the server returns a revealed view after a reveal call. */
export interface SupportUserView {
  id: string;
  displayName: string;
  phoneMasked: string | null;
  emailMasked: string | null;
  roles: string[];
  status: string;
  orders: LookupOrder[];
  tickets: LookupTicket[];
  sanctions: LookupSanction[];
  consents: LookupConsent[];
}

/** Contract: pii-reveal 200 body is exactly {email, phone}; both nullable. */
export interface RevealedContact {
  phone: string | null;
  email: string | null;
}

/** Masked search row. Names and contacts arrive masked; the reveal call is the only unmasking path. */
export interface UserSearchHit {
  id: string;
  displayName: string;
  phoneMasked: string | null;
  emailMasked: string | null;
  joinedAt: string | null;
  orderCount: number;
  nationalityCode: string | null;
}

/** Backend trust SanctionKind names and the ACTIVE or LIFTED status; shown in the support view. */
export interface LookupSanction {
  id: string;
  type: "WARN" | "LISTING_REMOVAL" | "SELLING_SUSPENSION" | "ACCOUNT_SUSPENSION";
  status: "ACTIVE" | "LIFTED";
  reason: string;
  issuedAt: string;
  expiresAt: string | null;
}

/** Support lookup. Reveal needs support:pii:reveal on the server; the audit reason is stored with the event. */
export const createUserLookupApi = (client: ApiClient) => ({
  search: (q: string, cursor?: string) => client.get<Page<UserSearchHit>>("/v1/admin/users/search", { q, cursor }),
  supportView: (id: string) => client.get<SupportUserView>(`/v1/admin/users/${id}/support-view`),
  reveal: (id: string, reason: string, stepUpHeaders?: Record<string, string>) =>
    client.send<RevealedContact>("POST", `/v1/admin/users/${id}/pii-reveal`, { reason }, stepUpHeaders),
  /** Withdrawal (탈퇴 처리): status DELETED on the existing status endpoint. */
  withdraw: (id: string) => client.send<void>("PATCH", `/v1/admin/users/${id}/status`, { status: "DELETED" }),
});

export type UserLookupApi = ReturnType<typeof createUserLookupApi>;
