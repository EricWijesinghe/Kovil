import { Button, Failed, Field, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { CategoryFilterSheet } from "../../src/category/CategoryFilterSheet";
import { useCategoryTree } from "../../src/category/useCategoryTree";
import { ProductGrid } from "../../src/components/ProductGrid";
import { useT } from "../../src/i18n";
import { SearchEmptyResults } from "../../src/search/SearchEmptyResults";
import { SearchEntryPanel } from "../../src/search/SearchEntryPanel";
import { SearchFilterBar } from "../../src/search/SearchFilterBar";
import { readRecentSearches, writeRecentSearches } from "../../src/search/recentSearches";
import {
  EMPTY_FILTERS,
  rememberSearch,
  withMySize,
  type SearchFilters,
} from "../../src/search/searchFilters";
import { useMySize } from "../../src/search/useMySize";
import { useSearch } from "../../src/search/useSearch";
import { LoginSheet } from "../../src/auth/LoginSheet";
import { useSession } from "../../src/session/SessionProvider";

const DEBOUNCE_MS = 250;

/**
 * Keyword search: before typing (recent and popular terms), results with a typo-correction notice,
 * filters, cursor infinite scroll (FR-CUS-007), and a no-result state with similar items (C-18 to C-20).
 */
export default function SearchScreen() {
  const { t } = useT();
  const [input, setInput] = useState("");
  const [filters, setFilters] = useState<SearchFilters>(EMPTY_FILTERS);
  const mySize = useMySize();
  useEffect(() => {
    if (mySize) setFilters((f) => withMySize(f, mySize));
  }, [mySize]);
  const [filterOpen, setFilterOpen] = useState(false);
  const { tree } = useCategoryTree();
  const [recent, setRecent] = useState<string[]>(readRecentSearches);
  useEffect(() => {
    writeRecentSearches(recent);
  }, [recent]);
  const { token } = useSession();
  const [loginOpen, setLoginOpen] = useState(false);
  useEffect(() => {
    const id = setTimeout(() => setFilters((f) => ({ ...f, q: input.trim(), exact: false })), DEBOUNCE_MS);
    return () => clearTimeout(id);
  }, [input]);
  // Filters only apply once the shopper has typed a term; the entry panel shows before that.
  const active = filters.q !== "";
  const search = useSearch(filters, active);
  const remember = (term: string) => setRecent((r) => rememberSearch(r, term));
  const pick = (term: string) => {
    setInput(term);
    remember(term);
  };
  return (
    <Screen>
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.md }}>
        <View style={{ flex: 1 }}>
          <Field
            value={input}
            onChangeText={setInput}
            onSubmitEditing={() => remember(input)}
            placeholder={t("shop.searchPlaceholder")}
            autoFocus
            returnKeyType="search"
            role="searchbox"
            accessibilityLabel={t("shop.searchLabel")}
          />
        </View>
        <Press onPress={() => router.back()} accessibilityLabel={t("shop.close")}>
          <Txt variant="bodyLg">{t("shop.close")}</Txt>
        </Press>
      </View>
      {!active ? (
        <SearchEntryPanel recent={recent} onPick={pick} onClear={() => setRecent([])} />
      ) : (
        <>
          <SearchFilterBar
            filters={filters}
            facets={search.facets}
            onChange={setFilters}
            onOpenFilters={() => setFilterOpen(true)}
          />
          {search.loading ? (
            <Loading />
          ) : search.error ? (
            <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={search.reload} />
          ) : search.items.length === 0 ? (
            <SearchEmptyResults
              similar={search.similar}
              onOpen={(p) => router.replace(`/(shop)/product/${p.id}`)}
              onAsk={() => (token ? router.push("/(shop)/community/write-question") : setLoginOpen(true))}
            />
          ) : (
            <>
              {search.didYouMean ? (
                <CorrectionNotice
                  corrected={search.didYouMean}
                  original={filters.q}
                  onUseOriginal={() => setFilters({ ...filters, exact: true })}
                />
              ) : null}
              <ProductGrid items={search.items} onOpen={(p) => router.replace(`/(shop)/product/${p.id}`)} />
              {search.moreError ? (
                <Txt variant="caption" tone={color.text}>
                  {t("shop.loadError")}
                </Txt>
              ) : null}
              {search.hasMore ? (
                <Button
                  label={t("shop.searchFilter.loadMore")}
                  kind="glass"
                  busy={search.loadingMore}
                  onPress={search.loadMore}
                />
              ) : null}
            </>
          )}
          <CategoryFilterSheet
            visible={filterOpen}
            filters={filters}
            sizes={search.facets?.sizes ?? []}
            colors={search.facets?.colors ?? []}
            categories={tree}
            categoryId={filters.categoryId}
            mySize={mySize}
            resultCount={search.items.length}
            onChange={setFilters}
            onPickCategory={(categoryId) => setFilters((f) => ({ ...f, categoryId }))}
            onClose={() => setFilterOpen(false)}
          />
        </>
      )}
      <LoginSheet visible={loginOpen} onClose={() => setLoginOpen(false)} />
    </Screen>
  );
}

/** One line under the filters: what was searched instead, and a way back to the shopper's own spelling. */
function CorrectionNotice({
  corrected,
  original,
  onUseOriginal,
}: {
  corrected: string;
  original: string;
  onUseOriginal: () => void;
}) {
  const { t } = useT();
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", alignItems: "center", gap: space.sm }}>
      <Txt variant="caption">{t("shop.search.correctedFor", { query: corrected })}</Txt>
      <Press onPress={onUseOriginal} accessibilityLabel={t("shop.search.insteadOf", { query: original })}>
        <Txt variant="caption" tone={color.brand.text}>
          {t("shop.search.insteadOf", { query: original })}
        </Txt>
      </Press>
    </View>
  );
}
