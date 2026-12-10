import { backing } from "../i18n/localeChoice";
import { RECENT_LIMIT } from "./searchFilters";

export const RECENT_SEARCH_KEY = "kovil.search.recent.v1";

/** Stored recent terms, newest first. Anything that is not a string list reads as empty. */
export function readRecentSearches(): string[] {
  const raw = backing().getItem(RECENT_SEARCH_KEY);
  if (!raw) return [];
  try {
    const parsed: unknown = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.filter((v): v is string => typeof v === "string").slice(0, RECENT_LIMIT) : [];
  } catch {
    return [];
  }
}

export function writeRecentSearches(terms: readonly string[]): void {
  backing().setItem(RECENT_SEARCH_KEY, JSON.stringify(terms.slice(0, RECENT_LIMIT)));
}
