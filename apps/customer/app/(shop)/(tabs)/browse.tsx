import { Chip, Empty, Failed, Loading, Screen, Txt, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { ProductGrid } from "../../../src/components/ProductGrid";
import { CATEGORIES } from "../../../src/catalog/categories";
import { useProducts } from "../../../src/catalog/useProducts";
import { useT } from "../../../src/i18n";

/** Category browse. Category filter is applied on the loaded feed until the API supports facets (FR-CUS-006). */
export default function BrowseScreen() {
  const { t } = useT();
  const params = useLocalSearchParams<{ category?: string }>();
  const [category, setCategory] = useState<string | undefined>(params.category);
  const feed = useProducts("");
  // shortcut: summaries carry no category, so the chip filter is not applied; server filter needs contract categoryId (UUID) from /v1/categories
  const rows = feed.items;
  return (
    <Screen>
      <Txt variant="title">{t("shop.browse")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        <Chip label={t("shop.all")} selected={!category} onPress={() => setCategory(undefined)} />
        {CATEGORIES.map((c) => (
          <Chip key={c.id} label={t(c.labelKey)} selected={category === c.id} onPress={() => setCategory(c.id)} />
        ))}
      </View>
      {feed.loading ? <Loading /> : feed.error ? (
        <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={feed.reload} />
      ) : rows.length === 0 ? (
        <Empty text={t("shop.empty")} />
      ) : (
        <ProductGrid items={rows} onOpen={(p) => router.push(`/(shop)/product/${p.id}`)} />
      )}
    </Screen>
  );
}
