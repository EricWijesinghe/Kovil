import { Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { searchCatalog } from "../api/search";
import type { ProductSummary } from "../api/types";
import { ProductGrid } from "../components/ProductGrid";
import { useT } from "../i18n";
import { EMPTY_FILTERS } from "./searchFilters";

const SIMILAR_COUNT = 4;

/** Fallback suggestions under an empty search. Popular items stand in for similar ones; hidden on failure. */
// shortcut: popularity stands in for similarity, no category match until the search API returns related items
export function SimilarProducts({ onOpen }: { onOpen: (p: ProductSummary) => void }) {
  const { t, locale } = useT();
  const [items, setItems] = useState<ProductSummary[]>([]);
  useEffect(() => {
    let alive = true;
    searchCatalog({ ...EMPTY_FILTERS, sort: "POPULAR" }, null, locale)
      .then((page) => { if (alive) setItems(page.items.slice(0, SIMILAR_COUNT)); })
      .catch(() => { if (alive) setItems([]); });
    return () => { alive = false; };
  }, [locale]);
  if (items.length === 0) return null;
  return (
    <View style={{ gap: space.md }}>
      <Txt variant="bodyLg">{t("searchEmpty.similar")}</Txt>
      <ProductGrid items={items} onOpen={onOpen} />
    </View>
  );
}
