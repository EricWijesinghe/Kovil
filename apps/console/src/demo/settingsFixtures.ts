import type { Role } from "../auth/policy";

// Demo data for the control center: a representative slice of the registry, not the full catalog.
type Dir = "UP" | "DOWN" | "NONE";

interface WireSpec {
  key: string;
  group: string;
  type: string;
  min?: number;
  max?: number;
  maxChars?: number;
  choices?: string[];
  defaultValue: unknown;
  scope: string;
  editors: Role[];
  critical: boolean;
  dangerDirection: Dir;
  tightenOnly: boolean;
  applies: string;
  readOnly: boolean;
  requires: string | null;
  pattern: string | null;
  widget: string | null;
}

const base = (key: string, group: string, type: string, defaultValue: unknown, critical: boolean, dir: Dir = "NONE"): WireSpec => ({
  key,
  group,
  type,
  defaultValue,
  scope: "GLOBAL",
  editors: critical ? ["DEVELOPER"] : ["ADMIN", "DEVELOPER"],
  critical,
  dangerDirection: dir,
  tightenOnly: false,
  applies: "INSTANT",
  readOnly: false,
  requires: null,
  pattern: null,
  widget: null,
});

export const DEMO_SPECS: WireSpec[] = [
  { ...base("store.name", "store", "TEXT", "KOVIL", false), maxChars: 60, applies: "CACHE_TTL" },
  { ...base("brand.primary_color", "store", "TEXT", "#5B3FD6", false), maxChars: 7, pattern: "^#[0-9A-Fa-f]{6}$", widget: "COLOR", applies: "CACHE_TTL" },
  { ...base("brand.action_color", "store", "TEXT", "#FFB547", false), maxChars: 7, pattern: "^#[0-9A-Fa-f]{6}$", widget: "COLOR", applies: "CACHE_TTL" },
  { ...base("brand.theme_preset", "store", "ENUM", "kovil-glass", false), choices: ["kovil-glass", "plain"], applies: "CACHE_TTL" },
  { ...base("checkout.enabled", "checkout", "BOOL", true, true, "DOWN") },
  { ...base("checkout.payment_request_hours", "checkout", "INT", 48, false, "DOWN"), min: 1, max: 720 },
  { ...base("checkout.min_order_krw", "checkout", "MONEY_KRW", 0, false, "UP"), min: 0, max: 1000000 },
  { ...base("returns.window_days", "returns", "INT", 7, false, "DOWN"), min: 0, max: 90 },
  { ...base("promo.max_discount_pct", "promo", "INT", 50, false, "UP"), min: 1, max: 90, tightenOnly: true },
  { ...base("ai.enabled", "ai", "BOOL", false, true, "DOWN") },
  { ...base("ai.monthly_budget_krw", "ai", "MONEY_KRW", 100000, true, "UP"), min: 0, max: 2000000, requires: "ai.enabled" },
  { ...base("security.session_idle_minutes", "security", "INT", 60, true, "UP"), min: 5, max: 43200 },
  { ...base("security.ip_allowlist_console", "security", "JSON", [], true, "UP"), pattern: "^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}/\\d{1,2}$", widget: "CIDR_LIST" },
  { ...base("app.min_version.customer_ios", "app", "SEMVER", "1.0.0", true, "UP") },
  { ...base("app.force_update_mode", "app", "ENUM", "soft", true, "UP"), choices: ["soft", "hard"] },
];

const capsFor = (role: Role, spec: WireSpec) => {
  const canWrite = spec.critical ? role === "DEVELOPER" : role === "ADMIN" || role === "DEVELOPER";
  const write = canWrite && !spec.readOnly;
  return {
    read: role === "ADMIN" || role === "DEVELOPER",
    write,
    step_up: write && (spec.critical || spec.dangerDirection !== "NONE"),
    change_request: write && spec.critical,
  };
};

const WIDGET_KEYS: Array<{ id: string; min: Role }> = [
  { id: "orders.today", min: "ADMIN" },
  { id: "payouts.due", min: "ADMIN" },
  { id: "ai.budget", min: "DEVELOPER" },
  { id: "fraud.queue", min: "ADMIN" },
  { id: "app.versions", min: "DEVELOPER" },
  { id: "system.health", min: "DEVELOPER" },
];

/** Capability map for a demo role, shaped like GET /v1/me/capabilities. */
export const demoCapabilities = (role: Role): Record<string, unknown> => {
  const out: Record<string, unknown> = {};
  for (const spec of DEMO_SPECS) out[spec.key] = capsFor(role, spec);
  for (const widget of WIDGET_KEYS) {
    const visible = role === "DEVELOPER" || (role === "ADMIN" && widget.min === "ADMIN");
    out[`dashboard.widget.${widget.id}`] = { read: visible, write: false, step_up: false, change_request: false };
  }
  return out;
};

/** Registry rows shaped like GET /v1/admin/settings/registry. */
export const demoRegistry = (): unknown[] =>
  DEMO_SPECS.map((spec) => ({ spec, value: spec.defaultValue, source: "DEFAULT", version: 0, editable: true }));

export const DEMO_HEALTH = [
  { id: "db", status: "OK", detail: null },
  { id: "queue.depth", status: "OK", detail: "0 queued" },
  { id: "outbox.lag", status: "OK", detail: "0 queued, oldest 0s" },
  { id: "webhook.lag", status: "UNMEASURED", detail: "not probed yet" },
  { id: "delivery.rate", status: "UNMEASURED", detail: "not probed yet" },
  { id: "ai.budget_burn", status: "OK", detail: "0 of 100000 KRW this month (0%)" },
  { id: "app.version_distribution", status: "UNMEASURED", detail: "not probed yet" },
  { id: "backup.last", status: "UNMEASURED", detail: "not probed yet" },
  { id: "integration.status", status: "UNMEASURED", detail: "not probed yet" },
  { id: "job.setting-schedule", status: "OK", detail: "last ran 42s ago" },
  { id: "sqs.events-sqs-consume", status: "UNMEASURED", detail: "measured by the worker role only" },
  { id: "host.resources", status: "OK", detail: "heap 41%, disk free 63%" },
  { id: "valkey", status: "UNMEASURED", detail: "disabled in this environment" },
];
