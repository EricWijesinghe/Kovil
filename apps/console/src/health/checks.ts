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
  | "job.lag"
  | "host.resources"
  | "valkey";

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
  { id: "job.lag", labelKey: "health.jobLag", controlKey: null },
  { id: "host.resources", labelKey: "health.host", controlKey: null },
  { id: "valkey", labelKey: "health.valkey", controlKey: null },
];

/** Settings route target for a check, or null when infra-managed. */
export const controlLink = (check: HealthCheckSpec): string | null =>
  check.controlKey === null ? null : `/settings?key=${encodeURIComponent(check.controlKey)}`;
