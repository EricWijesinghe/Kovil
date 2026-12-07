import type { DiffEntry } from "../api/types";
import type { SettingSpec } from "../schema/types";

export type Move = "UP" | "DOWN" | "UNKNOWN";

// Orders a value so direction can be read: booleans false<true, numbers by value, enums by choice index, lists by length.
const rankOf = (spec: SettingSpec | undefined, v: unknown): number | undefined => {
  if (typeof v === "boolean") return v ? 1 : 0;
  if (typeof v === "number") return v;
  if (Array.isArray(v)) return v.length;
  if (spec?.type === "ENUM" && typeof v === "string") {
    const idx = spec.choices?.indexOf(v) ?? -1;
    return idx < 0 ? undefined : idx;
  }
  return undefined;
};

/** Direction of a change. UNKNOWN (reset to null, unordered text) is treated as dangerous by the caller. */
export function moveOf(entry: DiffEntry, spec?: SettingSpec): Move {
  const from = rankOf(spec, entry.old);
  const to = rankOf(spec, entry.new);
  if (from === undefined || to === undefined || from === to) return "UNKNOWN";
  return to > from ? "UP" : "DOWN";
}

/** Confirm gate applies only when the change moves in the key's dangerous direction (or cannot be ordered). */
export function isDangerous(entry: DiffEntry, spec?: SettingSpec): boolean {
  if (entry.dangerDirection === "NONE") return false;
  const move = moveOf(entry, spec);
  return move === "UNKNOWN" || move === entry.dangerDirection;
}

export const dangerousKeys = (entries: readonly DiffEntry[], specOf: (key: string) => SettingSpec | undefined): string[] =>
  entries.filter((e) => isDangerous(e, specOf(e.key))).map((e) => e.key);

/** Verb shown on the confirm button, e.g. "Lower checkout.payment_request_hours". */
export const confirmVerb = (dangerDirection: DiffEntry["dangerDirection"]): "cc.verb.raise" | "cc.verb.lower" =>
  dangerDirection === "UP" ? "cc.verb.raise" : "cc.verb.lower";

/** Every dangerous key must be typed exactly; a missing or partial entry keeps the button disabled. */
export const confirmSatisfied = (keys: readonly string[], typed: Readonly<Record<string, string>>): boolean =>
  keys.every((k) => typed[k] === k);
