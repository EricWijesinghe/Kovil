import type { ApiClient } from "../../api/client";
import { stepUpHeaders } from "../../auth/stepUp";

// Wire shapes for /v1/admin/integrations and /v1/admin/change-requests (packages/api/openapi.yaml). camelCase.
export type IntegrationVendor =
  | "toss" | "solapi" | "juso" | "maps" | "kakao_login" | "google_login" | "apple_login"
  | "turnstile" | "translation" | "email" | "storage" | "push" | "delivery_tracker";
export type IntegrationStatus = "DORMANT" | "ACTIVE" | "ERROR";
export type FieldKind = "SECRET" | "VALUE" | "BOOL" | "ENUM";

export interface LastTest {
  ok: boolean;
  message: string;
  checkedAt: string;
}

export interface IntegrationField {
  key: string;
  name: string;
  kind: FieldKind;
  required: boolean;
  set: boolean;
  last4: string | null;
  /** Effective value for VALUE/BOOL/ENUM; always null for SECRET (write-only). */
  value: unknown;
  choices: string[] | null;
  updatedAt: string | null;
  updatedBy: string | null;
}

export interface Integration {
  vendor: IntegrationVendor;
  label: string;
  status: IntegrationStatus;
  lastTest: LastTest | null;
  fields: IntegrationField[];
}

export interface TestResult extends LastTest {
  status: IntegrationStatus;
}

export interface SetupSaved {
  key: string;
  secret: boolean;
  last4?: string | null;
}

export interface ChangeRequest {
  id: string;
  settingKey: string;
  /** Redacted for secrets: {redacted, last4} or {redacted, cleared}. Never render raw for a secret key. */
  proposedValue: unknown;
  status: "PENDING" | "APPLIED" | "CANCELLED";
  requestedAt: string;
  applicableAt: string;
  appliedAt: string | null;
}

const CHANGE_REQUEST_LIMIT = 50;

/** Typed client for integrations. Every rule (role, step-up, cooldown) is enforced by the server. */
export const createIntegrationsApi = (api: ApiClient) => ({
  list: async (): Promise<Integration[]> => (await api.get<{ vendors: Integration[] }>("/v1/admin/integrations")).vendors,
  test: (vendor: IntegrationVendor): Promise<TestResult> =>
    api.send<TestResult>("POST", `/v1/admin/integrations/${encodeURIComponent(vendor)}/test`),
  /** Recent change requests (first page). The server page is {items, nextCursor}. */
  changeRequests: async (): Promise<ChangeRequest[]> =>
    (await api.get<{ items: ChangeRequest[] }>("/v1/admin/change-requests", { limit: String(CHANGE_REQUEST_LIMIT) })).items,
  /** Critical write: creates a change request. For a SECRET, value is plaintext and "" clears it. */
  requestChange: (settingKey: string, value: unknown, idempotencyKey: string, stepUpToken?: string): Promise<ChangeRequest> =>
    api.send<ChangeRequest>("POST", "/v1/admin/change-requests", { settingKey, value }, {
      "Idempotency-Key": idempotencyKey,
      ...stepUpHeaders(stepUpToken),
    }),
  /** Setup card first save (DEVELOPER + step-up); 409 ALREADY_CONFIGURED once a value exists. */
  setup: (vendor: IntegrationVendor, field: string, value: string, stepUpToken?: string): Promise<SetupSaved> =>
    api.send<SetupSaved>(
      "PUT",
      `/v1/admin/integrations/${encodeURIComponent(vendor)}/fields/${encodeURIComponent(field)}`,
      { value },
      stepUpHeaders(stepUpToken),
    ),
  apply: (id: string, stepUpToken?: string): Promise<ChangeRequest> =>
    api.send<ChangeRequest>("POST", `/v1/admin/change-requests/${encodeURIComponent(id)}/apply`, undefined, stepUpHeaders(stepUpToken)),
});

export type IntegrationsApi = ReturnType<typeof createIntegrationsApi>;
