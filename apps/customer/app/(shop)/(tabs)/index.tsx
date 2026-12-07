import { Button, Empty, Failed, Glass, GlassTile, Loading, Press, Screen, Txt, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { ScrollView, StyleSheet } from "react-native";
import { ProductGrid } from "../../../src/components/ProductGrid";
import { CATEGORIES } from "../../../src/catalog/categories";
import { useProducts } from "../../../src/catalog/useProducts";
import { useT } from "../../../src/i18n";

/** Home: campaign banner slot, category strip, curated clothing feed (clothing launches first). */
export default function HomeScreen() {
  const { t } = useT();
  const feed = useProducts("");
  return (
    <Screen>
      <Press onPress={() => router.push("/(shop)/search")} accessibilityLabel={t("shop.search")} style={{ width: "100%" }}>
        <Glass radius={radius.pill} strong style={styles.search}>
          <Txt dim>{t("shop.searchPlaceholder")}</Txt>
        </Glass>
      </Press>
      <Glass radius={radius.lg} strong style={styles.banner}>
        <Txt variant="caption" faint>{t("shop.sponsoredLabel")}</Txt>
        <Txt variant="title">{t("shop.tagline")}</Txt>
        <Button label={t("shop.seeNew")} onPress={() => router.push("/(shop)/(tabs)/browse")} kind="glass" />
      </Glass>
      <Txt variant="bodyLg" style={{ fontWeight: "700" }}>{t("shop.categories")}</Txt>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.strip}>
        {CATEGORIES.map((c, i) => (
          <GlassTile key={c.id} index={i} label={t(c.labelKey)} width={140} onPress={() => router.push({ pathname: "/(shop)/(tabs)/browse", params: { category: c.id } })} />
        ))}
      </ScrollView>
      <Txt variant="bodyLg" style={{ fontWeight: "700" }}>{t("shop.curated")}</Txt>
      {feed.loading ? <Loading /> : feed.error ? (
        <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={feed.reload} />
      ) : feed.items.length === 0 ? (
        <Empty text={t("shop.empty")} />
      ) : (
        <ProductGrid items={feed.items} onOpen={(p) => router.push(`/(shop)/product/${p.id}`)} />
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  search: { paddingVertical: space.md, paddingHorizontal: space.lg },
  banner: { padding: space.lg, gap: space.sm, minHeight: 140, justifyContent: "flex-end" },
  strip: { gap: space.md, paddingVertical: space.xs },
});
