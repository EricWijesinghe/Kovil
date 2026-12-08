import type { Capabilities } from "../../schema/types";
import type { Integration, IntegrationField } from "../../integrations/integrationsApi";

export const SECRET_PLAINTEXT = "sk_live_SUPERSECRET_9f3a";

export const field = (over: Partial<IntegrationField> & Pick<IntegrationField, "key" | "name" | "kind">): IntegrationField => ({
  required: false,
  set: false,
  last4: null,
  value: null,
  choices: null,
  updatedAt: null,
  updatedBy: null,
  ...over,
});

export const TOSS: Integration = {
  vendor: "toss",
  label: "Toss Payments",
  status: "ACTIVE",
  lastTest: null,
  fields: [
    field({ key: "integrations.toss.enabled", name: "enabled", kind: "BOOL", value: true, set: true }),
    field({ key: "integrations.toss.mode", name: "mode", kind: "ENUM", value: "test", choices: ["test", "live"], set: true }),
    // A buggy server leaking `value` must still never render the plaintext.
    field({ key: "integrations.toss.secret_key", name: "secret_key", kind: "SECRET", set: true, last4: "9f3a", value: SECRET_PLAINTEXT }),
    field({ key: "integrations.toss.webhook_secret", name: "webhook_secret", kind: "SECRET" }),
  ],
};

const cap = (write: boolean) => ({ read: true, write, stepUp: write, changeRequest: write });

export const capsFor = (write: boolean): Capabilities => Object.fromEntries(TOSS.fields.map((f) => [f.key, cap(write)]));
