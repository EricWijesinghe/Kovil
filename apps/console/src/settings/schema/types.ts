import type { Role } from "../../auth/policy";

// Mirror of the server SettingSpec registry (control-center-spec.md 1.1). The server is authoritative.
export type SettingType =
  | "INT" | "DECIMAL" | "BOOL" | "TEXT" | "ENUM" | "JSON"
  | "MONEY_KRW" | "PERCENT" | "DURATION" | "SECRET_REF" | "SEMVER";

export type SettingScope = "GLOBAL" | "ENV_SEED" | "ROLE" | "SELLER" | "LOCALE" | "CATEGORY";
export type DangerDirection = "UP" | "DOWN" | "NONE";
export type ApplyMode = "INSTANT" | "CACHE_TTL" | "REBUILD" | "RESTART";
/** Custom widget slots. Any other field renders with the default control for its type. */
export type WidgetKind = "COLOR" | "CIDR_LIST" | "TEMPLATE";

export interface SettingSpec {
  key: string;
  group: string;
  type: SettingType;
  min?: number;
  max?: number;
  maxChars?: number;
  choices?: readonly string[];
  default: unknown;
  scope: SettingScope;
  editors: readonly Role[];
  critical: boolean;
  dangerDirection: DangerDirection;
  applies: ApplyMode;
  readOnly?: boolean;
  requires?: string;
  pattern?: string | null;
  tightenOnly?: boolean;
  widget?: WidgetKind;
}

/** Per-key capability from GET /v1/me/capabilities. Absent key = not visible to the caller. */
export interface KeyCapability {
  read: boolean;
  write: boolean;
  stepUp: boolean;
  changeRequest: boolean;
}

export type Capabilities = Readonly<Record<string, KeyCapability>>;

/** i18n keys for a setting's label and help text. Missing copy falls back to the raw key. */
export const labelKey = (key: string): string => `cc.key.${key}`;
export const helpKey = (key: string): string => `cc.help.${key}`;
