// System health checks. Each check names the setting that controls it so the UI can link there.
// `controlKey` null means infra-only (no setting can change it); the UI shows "managed by infra" instead.
export type CheckId =
  | "db"
  | "queue.depth"
  | "outbox.lag"
  | "webhook.lag"
  | "delivery.rate"
  | "ai.budget_burn"
  | "app.version_distribution"
  | "backup.last"
  | "integration.status"
  | "host.resources"
  | "valkey"
  | `job.${string}`
  | `sqs.${string}`;

export interface HealthCheckSpec {
  readonly id: CheckId;
  readonly labelKey: string;
  readonly controlKey: string | null;
}

export const HEALTH_CHECKS: readonly HealthCheckSpec[] = [
  { id: "db", labelKey: "health.db", controlKey: null },
  { id: "queue.depth", labelKey: "health.queueDepth", controlKey: "ops.read_only_mode" },
  { id: "outbox.lag", labelKey: "health.outboxLag", controlKey: "ops.read_only_mode" },
  { id: "webhook.lag", labelKey: "health.webhookLag", controlKey: "payments.webhook_secret_ref" },
  { id: "delivery.rate", labelKey: "health.deliveryRate", controlKey: "notify.channel.push" },
  { id: "ai.budget_burn", labelKey: "health.aiBudgetBurn", controlKey: "ai.monthly_budget_krw" },
  { id: "app.version_distribution", labelKey: "health.appVersions", controlKey: "app.min_version.customer_ios" },
  { id: "backup.last", labelKey: "health.lastBackup", controlKey: null },
  { id: "integration.status", labelKey: "health.integrations", controlKey: "integrations.payments.secret_ref" },
  { id: "host.resources", labelKey: "health.host", controlKey: null },
  { id: "valkey", labelKey: "health.valkey", controlKey: null },
];

/**
 * Rows the server emits per job and per SQS queue (`job.<name>`, `sqs.<consumer>`, `sqs.<consumer>.dlq`).
 * They are not in HEALTH_CHECKS because their set depends on what the worker registered.
 */
export const dynamicCheckGroup = (id: string): { labelKey: string; name: string } | null => {
  if (id.startsWith("job.")) return { labelKey: "health.jobLag", name: id.slice("job.".length) };
  if (id.startsWith("sqs.")) return { labelKey: "health.sqsDepth", name: id.slice("sqs.".length) };
  return null;
};

/** Settings route target for a check, or null when infra-managed. */
export const controlLink = (check: HealthCheckSpec): string | null =>
  check.controlKey === null ? null : `/settings?key=${encodeURIComponent(check.controlKey)}`;
