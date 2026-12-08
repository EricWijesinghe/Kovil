import { describe, expect, it } from "vitest";
import searchEn from "../../../../packages/i18n/locales/pending/c1-search-empty-and-typo.en.json";
import searchKo from "../../../../packages/i18n/locales/pending/c1-search-empty-and-typo.ko.json";
import wishlistEn from "../../../../packages/i18n/locales/pending/c1-browse-pdp-06-wishlist-cosmetics.en.json";
import wishlistKo from "../../../../packages/i18n/locales/pending/c1-browse-pdp-06-wishlist-cosmetics.ko.json";

const KEYS = [
  ["searchResults", "didYouMean"],
  ["searchEmpty", "similar"],
  ["searchEmpty", "askCommunity"],
] as const;

describe("c1 search and wishlist copy", () => {
  it.each(KEYS)("%s.%s exists in en and ko", (group, key) => {
    const en = searchEn as Record<string, Record<string, string>>;
    const ko = searchKo as Record<string, Record<string, string>>;
    expect(en[group]?.[key]).toBeTruthy();
    expect(ko[group]?.[key]).toBeTruthy();
  });

  it("didYouMean keeps the {query} placeholder in both locales", () => {
    expect(searchEn.searchResults.didYouMean).toContain("{query}");
    expect(searchKo.searchResults.didYouMean).toContain("{query}");
  });

  it("wishlist empty copy is registered in both locales", () => {
    expect(wishlistEn.wishlist.empty).toBeTruthy();
    expect(wishlistEn.wishlist.browse).toBeTruthy();
    expect(wishlistKo.wishlist.empty).toBeTruthy();
    expect(wishlistKo.wishlist.browse).toBeTruthy();
  });
});
