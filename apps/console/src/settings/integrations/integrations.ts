// Pure helpers for the Integrations screen. No React, no i18n: callers translate the returned keys.
import type { Capabilities } from "../schema/types";
import type { ChangeRequest, FieldKind, IntegrationField, IntegrationStatus } from "./integrationsApi";

export type StatusTone = "success" | "danger" | "neutral";

const STATUS_TONE: Record<IntegrationStatus, StatusTone> = { ACTIVE: "success", ERROR: "danger", DORMANT: "neutral" };

/** Badge tone per vendor status; unknown statuses render neutral rather than crash. */
export const statusTone = (status: string): StatusTone => STATUS_TONE[status as IntegrationStatus] ?? "neutral";

/** i18n key for a status tag. */
export const statusKey = (status: string): string =>
  status in STATUS_TONE ? `cc.integrations.status.${status}` : "cc.integrations.status.DORMANT";

const MASK = "••••";

/**
 * Masked display for a SECRET: "•••• last4" when set, null when not set.
 * Reads only `set` and `last4`; never `value`, so a server bug that leaks a value still cannot render it.
 */
export const maskSecret = (field: Pick<IntegrationField, "set" | "last4">): string | null => {
  if (!field.set) return null;
  const tail = (field.last4 ?? "").slice(-4);
  return tail ? `${MASK} ${tail}` : MASK;
};

/** The typed-confirmation gate for switching to live mode. Exact, case-sensitive. */
export const LIVE_WORD = "LIVE";
export const isLiveConfirmed = (typed: string): boolean => typed.trim() === LIVE_WORD;

/** Switching an ENUM named `mode` to `live` needs the typed confirmation. */
export const needsLiveConfirm = (field: Pick<IntegrationField, "kind" | "name">, next: unknown): boolean =>
  field.kind === "ENUM" && field.name === "mode" && next === "live";

/** Write controls render only when the capability for this registry key says write. */
export const canWrite = (caps: Capabilities, key: string): boolean => caps[key]?.write === true;

/** Fields edited as JSON (template_codes): an object value, or the known JSON field when still unset. */
export const isJsonField = (field: Pick<IntegrationField, "kind" | "name" | "value">): boolean =>
  field.kind === "VALUE" && (field.name === "template_codes" || (typeof field.value === "object" && field.value !== null));

export type ParsedInput = { ok: true; value: unknown } | { ok: false; errorKey: string };

/** Parses a VALUE input: JSON fields must be a JSON object; text fields are trimmed and non-empty. */
export const parseValueInput = (json: boolean, raw: string): ParsedInput => {
  if (!json) {
    const text = raw.trim();
    return text ? { ok: true, value: text } : { ok: false, errorKey: "cc.integrations.err.empty" };
  }
  try {
    const parsed: unknown = JSON.parse(raw);
    if (typeof parsed !== "object" || parsed === null || Array.isArray(parsed)) return { ok: false, errorKey: "cc.integrations.err.jsonObject" };
    return { ok: true, value: parsed };
  } catch {
    return { ok: false, errorKey: "cc.integrations.err.json" };
  }
};

/** Current value as editable text (JSON pretty-printed for objects). */
export const valueText = (value: unknown): string => {
  if (value === null || value === undefined) return "";
  return typeof value === "object" ? JSON.stringify(value, null, 2) : String(value);
};

/** Pending change requests for one key, newest first. */
export const pendingFor = (requests: readonly ChangeRequest[], key: string): ChangeRequest[] =>
  requests.filter((r) => r.status === "PENDING" && r.settingKey === key).sort((a, b) => b.requestedAt.localeCompare(a.requestedAt));

/** Apply is allowed once the cooldown has elapsed; the server re-checks (409 COOLDOWN_ACTIVE). */
export const canApply = (request: Pick<ChangeRequest, "applicableAt">, now: number): boolean => {
  const at = Date.parse(request.applicableAt);
  return Number.isFinite(at) && now >= at;
};

export type ProposedDisplay = { kind: "masked"; text: string } | { kind: "cleared" } | { kind: "hidden" } | { kind: "value"; text: string };

/**
 * What to show for a pending request's proposed value. For a SECRET key the raw value is never shown,
 * even if the server forgot to redact it.
 */
export const proposedDisplay = (kind: FieldKind, proposed: unknown): ProposedDisplay => {
  if (kind === "SECRET") {
    const p = (typeof proposed === "object" && proposed !== null ? proposed : {}) as { cleared?: unknown; last4?: unknown };
    if (p.cleared === true) return { kind: "cleared" };
    if (typeof p.last4 === "string" && p.last4) return { kind: "masked", text: maskSecret({ set: true, last4: p.last4 }) ?? MASK };
    return { kind: "hidden" };
  }
  return { kind: "value", text: valueText(proposed) };
};

/** Problem codes with dedicated copy; everything else falls back to the generic error mapper. */
export const KNOWN_ERROR_CODES = [
  "COOLDOWN_ACTIVE", "AUTH_FORBIDDEN", "VALIDATION_FAILED", "ILLEGAL_TRANSITION", "STEP_UP_REQUIRED", "ALREADY_CONFIGURED",
] as const;

/**
 * Setup card: an empty secret or text field can be saved once without the 24 h cooldown
 * (PUT /v1/admin/integrations/{vendor}/fields/{field}). Toggles, choices, JSON and stored values
 * stay on the change-request path. The server re-checks (409 ALREADY_CONFIGURED, e.g. env-backed).
 */
export const canSetupDirectly = (field: Pick<IntegrationField, "kind" | "name" | "set" | "value">): boolean => {
  if (field.kind === "SECRET") return !field.set;
  if (field.kind !== "VALUE" || isJsonField(field)) return false;
  return valueText(field.value).trim() === "";
};

export const errorKeyFor = (code: string | undefined): string | null =>
  code && (KNOWN_ERROR_CODES as readonly string[]).includes(code) ? `cc.integrations.err.${code}` : null;
