import { Button, Failed, Field, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useMemo, useRef, useState } from "react";
import { View } from "react-native";
import { CategoryFilterSheet, type CategoryChoice } from "../../src/category/CategoryFilterSheet";
import { findCategoryBySlug } from "../../src/category/categoryTree";
import { useCategoryTree } from "../../src/category/useCategoryTree";
import { ProductGrid } from "../../src/components/ProductGrid";
import { getFitProfile } from "../../src/fit/fitApi";
import { primaryUsualSize } from "../../src/fit/fitProfile";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";
import { SearchEmptyResults } from "../../src/search/SearchEmptyResults";
import { SearchEntryPanel } from "../../src/search/SearchEntryPanel";
import { SearchFilterBar } from "../../src/search/SearchFilterBar";
import { EMPTY_FILTERS, activeFilterCount, rememberSearch, type SearchFilters } from "../../src/search/searchFilters";
import { useSearch } from "../../src/search/useSearch";

const DEBOUNCE_MS = 250;

/**
 * Keyword search: before typing (recent and popular terms), results with a typo-correction notice,
 * filter sheet (category, my size, price, colour, free shipping), cursor infinite scroll (FR-CUS-007),
 * and a no-result state with similar items (C-18 to C-20).
 */
export default function SearchScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { tree } = useCategoryTree();
  const [input, setInput] = useState("");
  const [filters, setFilters] = useState<SearchFilters>(EMPTY_FILTERS);
  const [filterOpen, setFilterOpen] = useState(false);
  const [recent, setRecent] = useState<string[]>([]);
  const [mySize, setMySize] = useState<string | undefined>(undefined);
  const sizeSeeded = useRef(false);
  useEffect(() => {
    if (!token) return;
    // shortcut: a failed profile read leaves the size filter off; search itself still works
    getFitProfile(token).then((p) => setMySize(primaryUsualSize(p.usualSizes))).catch(() => setMySize(undefined));
  }, [token]);
  useEffect(() => {
    const id = setTimeout(() => {
      const q = input.trim();
      // My size starts on once, on the first typed query, from the survey size; the shopper can clear it.
      const seed = !sizeSeeded.current && q !== "" && mySize !== undefined;
      if (seed) sizeSeeded.current = true;
      setFilters((f) => ({ ...f, q, exact: false, size: seed ? mySize : f.size }));
    }, DEBOUNCE_MS);
    return () => clearTimeout(id);
  }, [input, mySize]);
  const active = filters.q !== "" || activeFilterCount(filters) > 0;
  const search = useSearch(filters, active);
  const categories = useMemo<CategoryChoice[]>(
    () =>
      (search.facets?.categories ?? []).flatMap((c) => {
        const node = findCategoryBySlug(tree, c.value);
        return node ? [{ id: node.id, name: node.name, count: c.count }] : [];
      }),
    [search.facets, tree],
  );
  const pick = (term: string) => {
    setInput(term);
    setRecent((r) => rememberSearch(r, term));
  };
  return (
    <Screen>
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.md }}>
        <View style={{ flex: 1 }}>
          <Field
            value={input}
            onChangeText={setInput}
            onSubmitEditing={() => setRecent((r) => rememberSearch(r, input))}
            placeholder={t("shop.searchPlaceholder")}
            autoFocus
            returnKeyType="search"
            accessibilityLabel={t("shop.search")}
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
          <SearchFilterBar filters={filters} onChange={setFilters} onOpenFilters={() => setFilterOpen(true)} />
          {search.loading ? <Loading /> : search.error ? (
            <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={search.reload} />
          ) : search.items.length === 0 ? (
            <SearchEmptyResults
              similar={search.similar}
              onOpen={(p) => router.replace(`/(shop)/product/${p.id}`)}
              onAsk={() => router.push("/(shop)/write-question")}
            />
          ) : (
            <>
              {search.didYouMean ? (
                <CorrectionNotice corrected={search.didYouMean} original={filters.q} onUseOriginal={() => setFilters({ ...filters, exact: true })} />
              ) : null}
              <ProductGrid items={search.items} onOpen={(p) => router.replace(`/(shop)/product/${p.id}`)} />
              {search.hasMore ? <Button label={t("shop.searchFilter.loadMore")} kind="glass" busy={search.loadingMore} onPress={search.loadMore} /> : null}
            </>
          )}
          <CategoryFilterSheet
            visible={filterOpen}
            filters={filters}
            sizes={search.facets?.sizes ?? []}
            colors={search.facets?.colors ?? []}
            categories={categories}
            total={search.total}
            onChange={setFilters}
            onClose={() => setFilterOpen(false)}
          />
        </>
      )}
    </Screen>
  );
}

/** One line under the filters: what was searched instead, and a way back to the shopper's own spelling. */
function CorrectionNotice({ corrected, original, onUseOriginal }: { corrected: string; original: string; onUseOriginal: () => void }) {
  const { t } = useT();
  return (
    <View style={{ flexDirection: "row", flexWrap: "wrap", alignItems: "center", gap: space.sm }}>
      <Txt variant="caption">{t("shop.search.correctedFor", { query: corrected })}</Txt>
      <Press onPress={onUseOriginal} accessibilityLabel={t("shop.search.insteadOf", { query: original })}>
        <Txt variant="caption" tone={color.brand.text}>{t("shop.search.insteadOf", { query: original })}</Txt>
      </Press>
    </View>
  );
}
