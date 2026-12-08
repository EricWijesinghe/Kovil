import { Button, Empty, Failed, Field, Loading, Press, Screen, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { ProductGrid } from "../../src/components/ProductGrid";
import { useT } from "../../src/i18n";
import { SearchFilterBar } from "../../src/search/SearchFilterBar";
import { SimilarProducts } from "../../src/search/SimilarProducts";
import { EMPTY_FILTERS, activeFilterCount, type SearchFilters } from "../../src/search/searchFilters";
import { useSearch } from "../../src/search/useSearch";

const DEBOUNCE_MS = 250;

/** Keyword search with sort, facet and free-shipping filters; cursor infinite scroll (FR-CUS-007). */
export default function SearchScreen() {
  const { t } = useT();
  const [input, setInput] = useState("");
  const [filters, setFilters] = useState<SearchFilters>(EMPTY_FILTERS);
  useEffect(() => {
    const id = setTimeout(() => setFilters((f) => ({ ...f, q: input.trim() })), DEBOUNCE_MS);
    return () => clearTimeout(id);
  }, [input]);
  const active = filters.q !== "" || activeFilterCount(filters) > 0;
  const search = useSearch(filters, active);
  return (
    <Screen>
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.md }}>
        <View style={{ flex: 1 }}>
          <Field value={input} onChangeText={setInput} placeholder={t("shop.searchPlaceholder")} autoFocus returnKeyType="search" accessibilityLabel={t("shop.search")} />
        </View>
        <Press onPress={() => router.back()} accessibilityLabel={t("shop.close")}>
          <Txt variant="bodyLg">{t("shop.close")}</Txt>
        </Press>
      </View>
      <SearchFilterBar filters={filters} facets={search.facets} onChange={setFilters} />
      {!active ? null : search.loading ? <Loading /> : search.error ? (
        <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={search.reload} />
      ) : search.items.length === 0 ? (
        <View style={{ gap: space.lg }}>
          <Empty icon="search" text={t("shop.noResults", { query: filters.q })} />
          <SimilarProducts onOpen={(p) => router.replace(`/(shop)/product/${p.id}`)} />
          <Button label={t("searchEmpty.askCommunity")} kind="glass" onPress={() => router.push("/(shop)/(tabs)/community")} />
        </View>
      ) : (
        <>
          {search.didYouMean ? (
            <Press onPress={() => setInput(search.didYouMean ?? "")} accessibilityRole="button" accessibilityLabel={t("searchResults.didYouMean", { query: search.didYouMean })}>
              <Txt variant="caption" dim>{t("searchResults.didYouMean", { query: search.didYouMean })}</Txt>
            </Press>
          ) : null}
          <ProductGrid items={search.items} onOpen={(p) => router.replace(`/(shop)/product/${p.id}`)} />
          {search.hasMore ? <Button label={t("shop.searchFilter.loadMore")} kind="glass" busy={search.loadingMore} onPress={search.loadMore} /> : null}
        </>
      )}
    </Screen>
  );
}
