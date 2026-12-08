import type { SettingSpec } from "./types";

// Client-side pre-check for instant feedback. The server re-validates every value on save.
const HEX = /^#[0-9A-Fa-f]{6}$/;
const IPV4_CIDR = /^(25[0-5]|2[0-4]\d|1?\d?\d)(\.(25[0-5]|2[0-4]\d|1?\d?\d)){3}\/(3[0-2]|[12]?\d)$/;
const IPV6_CIDR = /^[0-9A-Fa-f:]+\/(12[0-8]|1[01]\d|[1-9]?\d)$/;

/** Returns an i18n key describing the problem, or null when the value is acceptable. */
export function validateValue(spec: SettingSpec, value: unknown): string | null {
  if (value === null) return null; // null = reset to env seed or default
  if (spec.readOnly) return "cc.err.readOnly";
  switch (spec.type) {
    case "BOOL":
      return typeof value === "boolean" ? null : "cc.err.type";
    case "INT":
    case "DECIMAL":
    case "PERCENT":
    case "MONEY_KRW":
    case "DURATION":
      return validateNumber(spec, value);
    case "ENUM":
      return typeof value === "string" && spec.choices?.includes(value) ? null : "cc.err.choice";
    case "TEXT":
      return validateText(spec, value);
    case "SEMVER":
      return typeof value === "string" && /^\d+\.\d+\.\d+$/.test(value) ? null : "cc.err.semver";
    case "JSON":
      return validateJson(spec, value);
    case "SECRET_REF":
      return "cc.err.secret";
  }
}

function validateNumber(spec: SettingSpec, value: unknown): string | null {
  if (typeof value !== "number" || !Number.isFinite(value)) return "cc.err.number";
  if (spec.type === "INT" && !Number.isInteger(value)) return "cc.err.integer";
  if (spec.min !== undefined && value < spec.min) return "cc.err.min";
  if (spec.max !== undefined && value > spec.max) return "cc.err.max";
  return null;
}

function validateText(spec: SettingSpec, value: unknown): string | null {
  if (typeof value !== "string") return "cc.err.type";
  if (spec.maxChars !== undefined && value.length > spec.maxChars) return "cc.err.maxChars";
  if (spec.widget === "COLOR" && !HEX.test(value)) return "cc.err.hex";
  return null;
}

/** One CIDR per line; blank lines ignored. */
export function validateCidrs(text: string): string | null {
  const lines = text.split("\n").map((l) => l.trim()).filter(Boolean);
  const bad = lines.some((l) => !IPV4_CIDR.test(l) && !IPV6_CIDR.test(l));
  return bad ? "cc.err.cidr" : null;
}

function validateJson(spec: SettingSpec, value: unknown): string | null {
  if (spec.widget !== "CIDR_LIST") return typeof value === "object" ? null : "cc.err.type";
  if (!Array.isArray(value) || !value.every((v) => typeof v === "string")) return "cc.err.type";
  return validateCidrs(value.join("\n"));
}
