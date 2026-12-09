import { apiRequest } from "../api/client";

// Shapes follow docs/openapi-pending/privacy-ui.yaml (mirrors PrivacyDtos in backend/kovil-app/.../privacy/api).
export interface DocumentStatus {
  documentId: string;
  kind: string;
  version: string;
  required: boolean;
  accepted: boolean;
}

export interface ConsentStatus {
  documents: DocumentStatus[];
  reconsentRequired: boolean;
  breachRunbookUrl: string;
}

export interface DeletionView {
  requestedAt: string;
  piiPurgeAfter: string;
}

export interface ExportView {
  id: string;
  status: string;
  requestedAt: string;
  expiresAt: string;
  /** Relative to the API base, e.g. /v1/me/privacy/exports/{id}/download?exp=..&sig=.. ; null until ready. */
  downloadUrl: string | null;
}

const auth = (token: string) => ({ token });

export const getConsentStatus = (token: string) =>
  apiRequest<ConsentStatus>("/v1/me/privacy/consents", auth(token));

/** Server rejects the call unless every required document is included at its current version. */
export const acceptDocuments = (token: string, documentIds: string[]) =>
  apiRequest<ConsentStatus>("/v1/me/privacy/acceptances", { method: "POST", token, body: { documentIds } });

export type StepUpChannel = "EMAIL" | "PHONE";

/** OTP to the caller's own email or phone. Refused (400) when TOTP is enrolled or the channel has no contact. */
export const requestStepUpOtp = (token: string, channel: StepUpChannel) =>
  apiRequest<void>("/v1/auth/step-up/otp", { method: "POST", token, body: { channel } });

/** TOTP code when enrolled, else the OTP for `channel`. Returns the 5 min single-use step-up token. */
export const issueStepUpToken = (token: string, code: string, channel?: StepUpChannel) =>
  apiRequest<{ stepUpToken: string; expiresAt: string }>("/v1/auth/step-up", {
    method: "POST",
    token,
    body: { code, channel },
  });

/** Stored with the account (users.withdrawal_reason). Same four choices as the withdrawal screen. */
export type WithdrawalReason = "NOT_USING" | "LEAVING_KOREA" | "DELIVERY_PROBLEM" | "OTHER";

export const requestAccountDeletion = (token: string, stepUpToken: string, reason?: WithdrawalReason) =>
  apiRequest<DeletionView>("/v1/me/privacy/deletion", {
    method: "POST",
    token,
    stepUpToken,
    body: { confirm: true, ...(reason ? { reason } : {}) },
  });

export const requestDataExport = (token: string) =>
  apiRequest<ExportView>("/v1/me/privacy/exports", { method: "POST", token });

export const getDataExport = (token: string, id: string) =>
  apiRequest<ExportView>(`/v1/me/privacy/exports/${encodeURIComponent(id)}`, auth(token));

export interface DeletionBlockers {
  openOrders: number;
  openClaims: number;
  pointsBalance: number;
  couponCount: number;
  blocked: boolean;
}

/** Open orders and claims block deletion; points and coupons are what the buyer gives up. */
export const getDeletionBlockers = (token: string) =>
  apiRequest<DeletionBlockers>("/v1/me/privacy/deletion/blockers", auth(token));
