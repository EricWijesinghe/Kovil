import type { Capabilities, SettingSpec } from "../../schema/types";
import type { DiffEntry } from "../../api/types";

// One spec per wire type so the renderer and validator are exercised across the whole registry.
export const SPECS: SettingSpec[] = [
  { key: "t.bool", group: "t", type: "BOOL", default: true, scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "DOWN", applies: "INSTANT" },
  { key: "t.int", group: "t", type: "INT", min: 1, max: 100, default: 10, scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "t.decimal", group: "t", type: "DECIMAL", min: 0, max: 3, default: 1, scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "t.percent", group: "t", type: "PERCENT", min: 0, max: 100, default: 10, scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "t.money", group: "t", type: "MONEY_KRW", min: 0, max: 1000000, default: 0, scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "UP", applies: "INSTANT" },
  { key: "t.duration", group: "t", type: "DURATION", min: 5, max: 60, default: 5, scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "t.text", group: "t", type: "TEXT", maxChars: 60, default: "KOVIL", scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "CACHE_TTL" },
  { key: "t.enum", group: "t", type: "ENUM", choices: ["full", "percent"], default: "full", scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "t.json", group: "t", type: "JSON", default: ["mon"], scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "t.secret", group: "t", type: "SECRET_REF", default: null, scope: "GLOBAL", editors: ["DEVELOPER"], critical: true, dangerDirection: "NONE", applies: "RESTART" },
  { key: "t.semver", group: "t", type: "SEMVER", default: "1.0.0", scope: "GLOBAL", editors: ["DEVELOPER"], critical: true, dangerDirection: "UP", applies: "INSTANT" },
  { key: "t.color", group: "t", type: "TEXT", widget: "COLOR", default: "#8B70FF", scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "CACHE_TTL" },
  { key: "t.cidr", group: "t", type: "JSON", widget: "CIDR_LIST", default: [], scope: "GLOBAL", editors: ["DEVELOPER"], critical: true, dangerDirection: "UP", applies: "INSTANT" },
  { key: "t.template", group: "t", type: "TEXT", widget: "TEMPLATE", maxChars: 500, default: "", scope: "LOCALE", editors: ["ADMIN"], critical: false, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "ops.secret_hidden", group: "ops", type: "INT", default: 1, scope: "GLOBAL", editors: ["DEVELOPER"], critical: true, dangerDirection: "NONE", applies: "INSTANT" },
  { key: "checkout.payment_request_hours", group: "checkout", type: "INT", min: 1, max: 720, default: 48, scope: "GLOBAL", editors: ["ADMIN"], critical: false, dangerDirection: "DOWN", applies: "INSTANT" },
];

const ALL_READ = (keys: readonly string[]): Capabilities =>
  Object.fromEntries(keys.map((k) => [k, { read: true, write: true, stepUp: false, changeRequest: false }]));

export const ADMIN_CAPS: Capabilities = {
  ...ALL_READ(SPECS.filter((s) => s.key !== "ops.secret_hidden").map((s) => s.key)),
  "ops.secret_hidden": { read: false, write: false, stepUp: false, changeRequest: false },
};

export const diff = (over: Partial<DiffEntry> & Pick<DiffEntry, "key" | "old" | "new">): DiffEntry => ({
  dangerDirection: "NONE",
  critical: false,
  applies: "INSTANT",
  ...over,
});
