/** Guest recently viewed list: pure helpers, newest first, one entry per product. */
export const RECENT_CAP = 100;

export interface LocalRecentEntry {
  readonly id: string;
  readonly viewedAt: string;
}

export function addLocalRecent(list: readonly LocalRecentEntry[], id: string, viewedAt: string): LocalRecentEntry[] {
  return [{ id, viewedAt }, ...list.filter((e) => e.id !== id)].slice(0, RECENT_CAP);
}

const isEntry = (v: unknown): v is LocalRecentEntry => {
  if (typeof v !== "object" || v === null) return false;
  const e = v as { id?: unknown; viewedAt?: unknown };
  return typeof e.id === "string" && typeof e.viewedAt === "string";
};

/** Corrupt or foreign storage yields an empty list instead of throwing. */
export function parseLocalRecent(raw: string | null): LocalRecentEntry[] {
  if (!raw) return [];
  try {
    const data: unknown = JSON.parse(raw);
    return Array.isArray(data) ? data.filter(isEntry).slice(0, RECENT_CAP) : [];
  } catch {
    return [];
  }
}
