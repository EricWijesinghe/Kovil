import { describe, expect, it } from "vitest";
import { backing } from "../i18n/localeChoice";
import { RECENT_SEARCH_KEY, readRecentSearches, writeRecentSearches } from "./recentSearches";

describe("recent searches storage", () => {
  it("round-trips terms newest first and caps the list", () => {
    writeRecentSearches(["a", "b", "c", "d", "e", "f", "g", "h", "i", "j"]);
    expect(readRecentSearches()).toHaveLength(8);
    writeRecentSearches(["linen"]);
    expect(readRecentSearches()).toEqual(["linen"]);
  });

  it("reads anything that is not a list of strings as empty", () => {
    backing().setItem(RECENT_SEARCH_KEY, '{"x":1}');
    expect(readRecentSearches()).toEqual([]);
    backing().setItem(RECENT_SEARCH_KEY, "not json");
    expect(readRecentSearches()).toEqual([]);
  });
});
