import { Button, color, Empty, Failed, GlassCard, listEntering, ListSkeleton, Press, Price, radius, Screen, space, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { ApiError } from "../../../api/client";
import { listMyProducts, type SellerProductListItem } from "../../../api/catalog";
import { resumeSellerSale, setSellerOptionStock, setSellerPrice, stopSellerSale } from "../../../api/sellerMobile";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { InlineEditCell } from "./InlineEditCell";
import { productStatusView } from "./listView";
import { inlineStockVariant, parseKrwInput, parseStockInput, saleToggle } from "./quickEdit";

/** Product list (s-products): inline price and stock edit, stop or resume sale, and the per-row actions. */
export default function SellerProductList() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [items, setItems] = useState<SellerProductListItem[] | undefined>(undefined);
  const [error, setError] = useState(false);
  const [rowError, setRowError] = useState<string | null>(null);
  const load = () => {
    setError(false);
    listMyProducts(token).then(setItems, () => setError(true));
  };
  useEffect(load, [token]);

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

  const openDiscount = (p: SellerProductListItem) =>
    router.push({ pathname: "/(seller)/products/discount", params: { id: p.id, price: String(p.priceKrw) } });

  if (error) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={load} /></Screen>;
  if (!items) return <Screen><ListSkeleton /></Screen>;
  return (
    <Screen>
      <Button label={t("seller.newProduct")} kind="glass" onPress={() => router.push("/(seller)/products/wizard")} />
      {rowError ? <Txt variant="caption" tone={color.danger}>{rowError}</Txt> : null}
      {items.length === 0 ? <Empty text={t("seller.noProducts")} /> : items.map((p, i) => {
        const status = productStatusView(p);
        const stockVariant = inlineStockVariant(p.variants);
        const stockTotal = p.variants.reduce((sum, v) => sum + v.stock, 0);
        const toggle = saleToggle(p.status);
        return (
          <Animated.View key={p.id} entering={listEntering(i, reduced)}>
            <GlassCard>
              <Press onPress={() => openDiscount(p)} style={{ borderRadius: radius.md, gap: space.xs }}>
                <Txt variant="bodyLg">{p.title}</Txt>
              </Press>
              <InlineEditCell
                accessibilityLabel={t("seller.product.quickEdit.price")}
                display={<Price krw={p.priceKrw} />}
                initial={String(p.priceKrw)}
                parse={parseKrwInput}
                describeError={describeError}
                onSave={(price) => write(() => setSellerPrice(token, p.id, price))}
              />
              {stockVariant ? (
                <InlineEditCell
                  accessibilityLabel={t("seller.product.quickEdit.stock")}
                  display={<Txt variant="caption">{t("seller.product.quickEdit.stockValue", { count: stockVariant.stock })}</Txt>}
                  initial={String(stockVariant.stock)}
                  parse={parseStockInput}
                  describeError={describeError}
                  onSave={(stock) => write(() => setSellerOptionStock(token, p.id, stockVariant.id, stock).then(() => undefined))}
                />
              ) : (
                <Press onPress={() => router.push({ pathname: "/(seller)/products/options", params: { id: p.id } })}>
                  <Txt variant="caption">{t("seller.product.quickEdit.stockValue", { count: stockTotal })}</Txt>
                </Press>
              )}
              <Txt variant="caption" dim>{t("seller.variantCount", { count: p.variants.length })}</Txt>
              <Txt variant="caption" tone={status.danger ? color.danger : undefined}>{t(status.labelKey)}</Txt>
              {status.note !== null ? <Txt variant="caption" dim>{status.note || t("seller.product.noReason")}</Txt> : null}
              <Button label={t("sellerDiscount.open")} kind="glass" onPress={() => openDiscount(p)} />
              {toggle ? (
                <Button
                  label={toggle === "stop" ? t("seller.product.quickEdit.stopSale") : t("seller.product.quickEdit.resumeSale")}
                  kind="glass"
                  onPress={() => toggleSale(p)}
                />
              ) : null}
              <Button label={t("soldOut.title")} kind="glass" onPress={() => router.push({ pathname: "/(seller)/products/options", params: { id: p.id } })} />
              {p.status === "TAKEN_DOWN" ? <Button label={t("sellerDeleted.viewReason")} kind="glass" onPress={() => router.push(`/(seller)/products/deleted/${encodeURIComponent(p.id)}`)} /> : null}
            </GlassCard>
          </Animated.View>
        );
      })}
    </Screen>
  );
}
