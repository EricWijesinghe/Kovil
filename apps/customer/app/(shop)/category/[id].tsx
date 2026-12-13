import { Button, Chip, Empty, Failed, Icon, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { ProductGrid } from "../../../src/components/ProductGrid";
import { CategoryFilterSheet } from "../../../src/category/CategoryFilterSheet";
import { CategorySortSheet } from "../../../src/category/CategorySortSheet";
import { CATEGORY_SORTS } from "../../../src/category/categoryQuery";
import { findCategory } from "../../../src/category/categoryTree";
import { useCategoryProducts } from "../../../src/category/useCategoryProducts";
import { useMySize } from "../../../src/search/useMySize";
import { useCategoryTree } from "../../../src/category/useCategoryTree";
import { useT } from "../../../src/i18n";
import { EMPTY_FILTERS, withMySize, type SearchFilters, type SearchSort } from "../../../src/search/searchFilters";

/** Product list for one category: sub category chips, filter and sort sheets (C-19, C-22). */
export default function CategoryListScreen() {
  const { t } = useT();
  const { id, name } = useLocalSearchParams<{ id: string; name?: string }>();
  const { tree } = useCategoryTree();
  const node = findCategory(tree, id);
  const [selectedId, setSelectedId] = useState(id);
  const [filters, setFilters] = useState<SearchFilters>(EMPTY_FILTERS);
  const mySize = useMySize();
  useEffect(() => {
    if (mySize) setFilters((f) => withMySize(f, mySize));
  }, [mySize]);
  const [sortOpen, setSortOpen] = useState(false);
  const [filterOpen, setFilterOpen] = useState(false);
  const list = useCategoryProducts(selectedId, filters);
  const sortLabel = t(
    CATEGORY_SORTS.find((s) => s.value === filters.sort)?.labelKey ?? "category.sort.recommended",
  );
  const openSheet = () => setFilterOpen(true);

  return (
    <Screen scroll={false}>
      <View style={styles.header}>
        <Press onPress={() => router.back()} accessibilityLabel={t("shop.close")}>
          <View style={styles.back}>
            <Icon name="chevron" size={22} color={color.text} />
          </View>
        </Press>
        <Txt variant="headline" style={styles.title}>
          {node?.name ?? name ?? ""}
        </Txt>
        <Press
          onPress={() => router.push("/(shop)/search")}
          accessibilityLabel={t("shop.searchLabel")}
          style={styles.action}
        >
          <Icon name="search" size={22} color={color.text} />
        </Press>
        <Press
          onPress={() => router.push("/(shop)/(tabs)/cart")}
          accessibilityLabel={t("shop.cart")}
          style={styles.action}
        >
          <Icon name="bag" size={22} color={color.text} />
        </Press>
      </View>
      {node && node.children.length > 0 ? (
        <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
          <Chip
            label={t("category.all", { name: node.name })}
            selected={selectedId === id}
            onPress={() => setSelectedId(id)}
          />
          {node.children.map((c) => (
            <Chip
              key={c.id}
              label={c.name}
              selected={selectedId === c.id}
              onPress={() => setSelectedId(c.id)}
            />
          ))}
        </ScrollView>
      ) : null}
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
        <Chip label={t("category.filter.mySize")} selected={!!filters.size} onPress={openSheet} />
        <Chip
          label={t("category.filter.price")}
          selected={filters.minPriceKrw !== undefined || filters.maxPriceKrw !== undefined}
          onPress={openSheet}
        />
        <Chip label={t("category.filter.color")} selected={!!filters.color} onPress={openSheet} />
        <Chip
          label={t("shop.searchFilter.freeShipping")}
          selected={filters.freeShipping}
          onPress={() => setFilters((f) => ({ ...f, freeShipping: !f.freeShipping }))}
        />
      </ScrollView>
      <View style={styles.countBar}>
        <Txt variant="caption" dim>
          {t("category.count", { count: list.items.length })}
        </Txt>
        <Press
          onPress={() => setSortOpen(true)}
          accessibilityLabel={t("category.sort.title")}
          style={styles.sortBtn}
        >
          <Txt variant="caption">{sortLabel}</Txt>
          <Icon name="sort" size={14} color={color.text} />
        </Press>
      </View>
      {list.loading ? (
        <Loading />
      ) : list.error ? (
        <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={list.reload} />
      ) : list.items.length === 0 ? (
        <Empty icon="grid" text={t("category.empty")} />
      ) : (
        <ScrollView showsVerticalScrollIndicator={false}>
          <ProductGrid items={list.items} onOpen={(p) => router.push(`/(shop)/product/${p.id}`)} />
          {list.hasMore ? (
            <Button
              label={t("shop.searchFilter.loadMore")}
              kind="glass"
              busy={list.loadingMore}
              onPress={list.loadMore}
            />
          ) : null}
        </ScrollView>
      )}
      <CategorySortSheet
        visible={sortOpen}
        value={filters.sort}
        onPick={(sort: SearchSort) => setFilters((f) => ({ ...f, sort }))}
        onClose={() => setSortOpen(false)}
      />
      <CategoryFilterSheet
        visible={filterOpen}
        filters={filters}
        sizes={list.facets?.sizes ?? []}
        colors={list.facets?.colors ?? []}
        categories={node?.children ?? []}
        categoryId={selectedId}
        mySize={mySize}
        resultCount={list.items.length}
        onChange={setFilters}
        onPickCategory={setSelectedId}
        onClose={() => setFilterOpen(false)}
      />
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { flexDirection: "row", alignItems: "center", gap: space.md },
  title: { flex: 1 },
  action: { padding: space.xs },
  back: { transform: [{ rotate: "180deg" }] },
  chips: { gap: space.sm, paddingVertical: space.xs },
  countBar: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    paddingVertical: space.sm,
  },
  sortBtn: { flexDirection: "row", alignItems: "center", gap: space.xs },
});
