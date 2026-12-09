import type { ApiClient } from "./client";

/** Why an admin opens personal information. Mirrors the server enum RevealPurpose (A-22). */
export const REVEAL_PURPOSES = ["SHIPPING_INQUIRY", "PAYMENT_REFUND", "LAW_ENFORCEMENT", "OTHER"] as const;
export type RevealPurpose = (typeof REVEAL_PURPOSES)[number];

/** Member search row. Name, email and phone arrive masked; the server never sends raw contacts here. */
export interface MaskedMember {
  id: string;
  name: string | null;
  emailMasked: string | null;
  phoneMasked: string | null;
  status: "ACTIVE" | "LOCKED" | "DELETED";
  joinedAt: string;
}

/** Contract: pii-reveal 200 body is exactly {email, phone}; both nullable. */
export interface RevealedContact {
  phone: string | null;
  email: string | null;
}

/** Member search and reveal. Reveal needs support:pii:reveal on the server plus a step-up token. */
export const createUserLookupApi = (client: ApiClient) => ({
  search: (q: string) => client.get<MaskedMember[]>("/v1/admin/users/search", { q }),
  reveal: (id: string, purpose: RevealPurpose, reason: string, stepUpHeaders?: Record<string, string>) =>
    client.send<RevealedContact>("POST", `/v1/admin/users/${id}/pii-reveal`, { purpose, reason }, stepUpHeaders),
});

export type UserLookupApi = ReturnType<typeof createUserLookupApi>;
