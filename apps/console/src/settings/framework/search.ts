import type { Capabilities, SettingSpec } from "../schema/types";

export interface SettingCopy {
  label: string;
  help: string;
}

export interface SettingHit extends SettingCopy {
  key: string;
  group: string;
}

const DEFAULT_LIMIT = 20;

/**
 * Ctrl+K index. Keys the caller cannot read (absent or read=false in capabilities) never appear,
 * so hidden keys leak neither by label nor by help text. Hits open the field, not the group.
 */
export function searchSettings(
  specs: readonly SettingSpec[],
  caps: Capabilities,
  copyOf: (key: string) => SettingCopy,
  query: string,
  limit = DEFAULT_LIMIT,
): SettingHit[] {
  const tokens = query.trim().toLowerCase().split(/\s+/).filter(Boolean);
  if (tokens.length === 0) return [];
  const hits: SettingHit[] = [];
  for (const spec of specs) {
    if (caps[spec.key]?.read !== true) continue;
    const copy = copyOf(spec.key);
    const haystack = `${spec.key} ${spec.group} ${copy.label} ${copy.help}`.toLowerCase();
    if (tokens.every((t) => haystack.includes(t))) hits.push({ key: spec.key, group: spec.group, ...copy });
    if (hits.length >= limit) break;
  }
  return hits;
}
