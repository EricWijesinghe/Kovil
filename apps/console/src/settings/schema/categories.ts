import type { Capabilities, SettingSpec } from "./types";

/** Category order from control-center-spec section 2. Groups outside this list sort last. */
export const CATEGORY_ORDER = [
  "store", "catalog", "checkout", "shipping", "returns", "promo", "benefits", "ads", "notify", "i18n", "search", "ai",
  "trust", "fraud", "seller", "security", "ops", "app", "integrations", "data",
] as const;

export interface CategoryEntry {
  group: string;
  count: number;
}

/** Groups the caller can read at least one key of, in spec order. Pure: capabilities decide visibility. */
export function categoriesOf(specs: readonly SettingSpec[], caps: Capabilities): CategoryEntry[] {
  const counts = new Map<string, number>();
  for (const spec of specs) {
    if (caps[spec.key]?.read !== true) continue;
    counts.set(spec.group, (counts.get(spec.group) ?? 0) + 1);
  }
  const rank = (g: string) => {
    const idx = (CATEGORY_ORDER as readonly string[]).indexOf(g);
    return idx < 0 ? CATEGORY_ORDER.length : idx;
  };
  return [...counts.entries()]
    .map(([group, count]) => ({ group, count }))
    .sort((a, b) => rank(a.group) - rank(b.group) || a.group.localeCompare(b.group));
}
