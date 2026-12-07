import type { ApiClient } from "./client";
import type { SanctionView } from "./trust";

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
  sanctions: SanctionView[];
  consents: LookupConsent[];
}

/** Contract: pii-reveal 200 body is exactly {email, phone}; both nullable. */
export interface RevealedContact {
  phone: string | null;
  email: string | null;
}

export interface UserSearchHit {
  id: string;
  displayName: string;
  phoneMasked: string | null;
}

/** Support lookup. Reveal needs support:pii:reveal on the server; the audit reason is stored with the event. */
export const createUserLookupApi = (client: ApiClient) => ({
  search: (q: string) => client.get<UserSearchHit[]>("/v1/admin/users/search", { q }),
  supportView: (id: string) => client.get<SupportUserView>(`/v1/admin/users/${id}/support-view`),
  reveal: (id: string, reason: string, stepUpHeaders?: Record<string, string>) =>
    client.send<RevealedContact>("POST", `/v1/admin/users/${id}/pii-reveal`, { reason }, stepUpHeaders),
});

export type UserLookupApi = ReturnType<typeof createUserLookupApi>;
