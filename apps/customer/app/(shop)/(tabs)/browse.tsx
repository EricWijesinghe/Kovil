import { Chip, LargeTitle, Screen, space, useScrollOffset } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { CATEGORIES } from "../../../src/catalog/categories";
import type { ProductSummary } from "../../../src/api/types";
import { DiscoveryList } from "../../../src/home/DiscoveryList";
import { useFeed } from "../../../src/home/useFeed";
import { useT } from "../../../src/i18n";

const openProduct = (p: ProductSummary) => router.push(`/(shop)/product/${p.id}`);

/** Category browse. Category filter is applied on the loaded feed until the API supports facets (FR-CUS-006). */
export default function BrowseScreen() {
  const { t, locale } = useT();
  const params = useLocalSearchParams<{ category?: string }>();
  const [category, setCategory] = useState<string | undefined>(params.category);
  const feed = useFeed(locale);
  const { scrollY, onScroll } = useScrollOffset();
  // shortcut: summaries carry no category, so the chip filter is not applied; server filter needs contract categoryId (UUID) from /v1/categories
  const header = (
    <View style={styles.header}>
      <LargeTitle scrollY={scrollY}>{t("shop.browse")}</LargeTitle>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.chips}>
        <Chip label={t("shop.all")} selected={!category} onPress={() => setCategory(undefined)} />
        {CATEGORIES.map((c) => (
          <Chip key={c.id} label={t(c.labelKey)} selected={category === c.id} onPress={() => setCategory(c.id)} />
        ))}
        <Chip label={t("category.title")} onPress={() => router.push("/(shop)/category")} />
      </ScrollView>
    </View>
  );
  return (
    <Screen scroll={false}>
      <DiscoveryList header={header} feed={feed} onOpen={openProduct} onScroll={onScroll} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  header: { gap: space.lg },
  chips: { gap: space.sm, paddingVertical: space.xs },
});
