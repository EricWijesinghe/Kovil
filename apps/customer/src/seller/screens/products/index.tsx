import { Button, Chip, color, Empty, Failed, Field, listEntering, ListSkeleton, Screen, space, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useMemo, useState } from "react";
import { Platform, View } from "react-native";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { ApiError } from "../../../api/client";
import { listMyProducts, type SellerProductListItem } from "../../../api/catalog";
import { setSellerOptionStock } from "../../../api/sellerMobile";
import { resumeSellerSale, setSellerPrice, stopSellerSale } from "../../../api/sellerProductQuickEdit";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { ProductRow } from "./ProductRow";
import { useProductStrings } from "./productStrings";
import { PRODUCT_TABS, categoriesOf, filterProducts, type ProductTab } from "./listView";
import { downloadProductsCsv } from "./productCsv";
import { saleToggle } from "./quickEdit";

const TAB_KEY: Record<ProductTab, string> = {
  ALL: "seller.productList.tabAll",
  ON_SALE: "seller.productList.tabOnSale",
  SOLD_OUT: "seller.productList.tabSoldOut",
  STOPPED: "seller.productList.tabStopped",
  DELETED: "seller.productList.tabDeleted",
};

/** Product list (s-products): status tabs, search, category, Excel download, and inline price and stock edit per row. */
export default function SellerProductList() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [items, setItems] = useState<SellerProductListItem[] | undefined>(undefined);
  const [error, setError] = useState(false);
  const [rowError, setRowError] = useState<string | null>(null);
  const [tab, setTab] = useState<ProductTab>("ALL");
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("");
  const strings = useProductStrings();
  const load = () => {
    setError(false);
    listMyProducts(token).then(setItems, () => setError(true));
  };
  useEffect(load, [token]);

  const visible = useMemo(() => filterProducts(items ?? [], { tab, query, category }), [items, tab, query, category]);
  const categories = useMemo(() => categoriesOf(items ?? []), [items]);

  const describeError = (e: unknown): string =>
    e instanceof ApiError && e.code === "PRICE_LOCKED" ? t("seller.product.priceLocked") : t("seller.product.quickEdit.failed");

  /** Runs a row write and reloads the list on success; a failure is shown by the caller. */
  const write = (action: () => Promise<void>): Promise<void> => action().then(load);

  const toggleSale = (p: SellerProductListItem) => {
    const next = saleToggle(p.status);
    if (next === null) return;
    setRowError(null);
    write(() => (next === "stop" ? stopSellerSale(token, p.id) : resumeSellerSale(token, p.id))).catch(() =>
      setRowError(t("seller.product.quickEdit.failed")),
    );
  };

  if (error) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={load} /></Screen>;
  if (!items || !strings) return <Screen><ListSkeleton /></Screen>;
  return (
    <Screen>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {PRODUCT_TABS.map((tb) => (
          <Chip key={tb} label={t(TAB_KEY[tb])} selected={tab === tb} onPress={() => setTab(tb)} />
        ))}
      </View>
      <Field label={t("seller.productList.search")} value={query} onChangeText={setQuery} />
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm, alignItems: "center" }}>
        <Chip label={t("seller.productList.allCategories")} selected={category === ""} onPress={() => setCategory("")} />
        {categories.map((c) => (
          <Chip key={c} label={c} selected={category === c} onPress={() => setCategory(c)} />
        ))}
        {Platform.OS === "web" ? (
          <Button label={t("seller.productList.download")} kind="glass" onPress={() => downloadProductsCsv(visible)} />
        ) : null}
        <Button label={t("seller.newProduct")} kind="primary" onPress={() => router.push("/(seller)/products/wizard")} />
        <Button label={t("seller.bulk.title")} kind="primary" onPress={() => router.push("/(seller)/products/bulk")} />
      </View>
      {rowError ? <Txt variant="caption" tone={color.danger}>{rowError}</Txt> : null}
      {items.length === 0 ? <Empty text={t("seller.noProducts")} /> : null}
      {items.length > 0 && visible.length === 0 ? <Txt variant="caption" dim>{t("seller.productList.emptyFiltered")}</Txt> : null}
      {visible.map((p, i) => (
        <Animated.View key={p.id} entering={listEntering(i, reduced)}>
          <ProductRow
            p={p}
            describeError={describeError}
            onSavePrice={(price) => write(() => setSellerPrice(token, p.id, price))}
            onSaveStock={(variantId, stock) => write(() => setSellerOptionStock(token, p.id, variantId, stock).then(() => undefined))}
            onToggleSale={() => toggleSale(p)}
            onOpenDiscount={() => router.push({ pathname: "/(seller)/products/discount", params: { id: p.id, price: String(p.priceKrw) } })}
            onOpenOptions={() => router.push({ pathname: "/(seller)/products/options", params: { id: p.id } })}
          />
        </Animated.View>
      ))}
    </Screen>
  );
}
