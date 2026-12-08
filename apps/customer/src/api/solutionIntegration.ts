import { apiRequest } from "./client";

// Contract: /v1/seller/integration (solution module, SolutionIntegrationController).
export type IntegrationStatus = "NOT_CONNECTED" | "CONNECTED" | "DISCONNECTED";
export type SyncScope = "PRODUCT" | "STOCK" | "ORDER" | "INVOICE" | "TRACKING";

export interface SyncMetrics {
  products: number;
  stock: number;
  tracking: number;
}

export interface IntegrationView {
  status: IntegrationStatus;
  solutionName: string | null;
  apiKeyPrefix: string | null;
  lastSyncAt: string | null;
  metrics: SyncMetrics;
}

/** The plaintext key is returned once, at issue or rotate. */
export interface IssuedApiKey {
  apiKey: string;
  apiKeyPrefix: string;
}

export interface SyncError {
  occurredAt: string;
  scope: SyncScope;
  message: string;
}

export const getIntegration = (token: string) =>
  apiRequest<IntegrationView>("/v1/seller/integration", { token });

export const issueApiKey = (token: string, solutionName: string) =>
  apiRequest<IssuedApiKey>("/v1/seller/integration/api-key", { method: "POST", token, body: { solutionName } });

export const disconnectIntegration = (token: string) =>
  apiRequest<void>("/v1/seller/integration/disconnect", { method: "POST", token });

export const listSyncErrors = (token: string) =>
  apiRequest<SyncError[]>("/v1/seller/integration/errors", { token });
