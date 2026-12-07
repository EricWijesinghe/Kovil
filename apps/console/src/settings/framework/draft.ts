import type { SettingSpec } from "../schema/types";
import { validateValue } from "../schema/validate";
import type { ChangeSet } from "../api/types";

const same = (a: unknown, b: unknown): boolean => JSON.stringify(a) === JSON.stringify(b);

/** Only keys whose draft differs from the effective value are sent (server diffs too, 1.3). */
export const changedEntries = (effective: Readonly<Record<string, unknown>>, drafts: Readonly<Record<string, unknown>>): ChangeSet =>
  Object.fromEntries(Object.entries(drafts).filter(([key, value]) => !same(effective[key], value)));

export const hasChanges = (changes: ChangeSet): boolean => Object.keys(changes).length > 0;

/** Errors for drafted keys only, as key -> i18n key. Empty object means the whole save may proceed. */
export const draftErrors = (specs: readonly SettingSpec[], drafts: Readonly<Record<string, unknown>>): Record<string, string> => {
  const errors: Record<string, string> = {};
  for (const spec of specs) {
    if (!(spec.key in drafts)) continue;
    const err = validateValue(spec, drafts[spec.key]);
    if (err) errors[spec.key] = err;
  }
  return errors;
};
