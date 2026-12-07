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

export const requestAccountDeletion = (token: string) =>
  apiRequest<DeletionView>("/v1/me/privacy/deletion", { method: "POST", token, body: { confirm: true } });

export const requestDataExport = (token: string) =>
  apiRequest<ExportView>("/v1/me/privacy/exports", { method: "POST", token });

export const getDataExport = (token: string, id: string) =>
  apiRequest<ExportView>(`/v1/me/privacy/exports/${encodeURIComponent(id)}`, auth(token));
