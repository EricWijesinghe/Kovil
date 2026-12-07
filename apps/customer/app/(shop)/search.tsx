import { Empty, Failed, Field, Loading, Press, Screen, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { ProductGrid } from "../../src/components/ProductGrid";
import { useProducts } from "../../src/catalog/useProducts";
import { useT } from "../../src/i18n";

const DEBOUNCE_MS = 250;

/** Keyword search (FR-CUS-007). Debounced so typing does not fire a request per key. */
export default function SearchScreen() {
  const { t } = useT();
  const [input, setInput] = useState("");
  const [query, setQuery] = useState("");
  useEffect(() => {
    const id = setTimeout(() => setQuery(input.trim()), DEBOUNCE_MS);
    return () => clearTimeout(id);
  }, [input]);
  const feed = useProducts(query);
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
      {query === "" ? null : feed.loading ? <Loading /> : feed.error ? (
        <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={feed.reload} />
      ) : feed.items.length === 0 ? (
        <Empty text={t("shop.noResults", { query })} />
      ) : (
        <ProductGrid items={feed.items} onOpen={(p) => router.replace(`/(shop)/product/${p.id}`)} />
      )}
    </Screen>
  );
}
