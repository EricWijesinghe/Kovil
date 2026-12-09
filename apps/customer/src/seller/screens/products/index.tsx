import { Button, color, Empty, Failed, GlassCard, listEntering, ListSkeleton, Press, Price, radius, Screen, space, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { listMyProducts, type SellerProductListItem } from "../../../api/catalog";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { productStatusView } from "./listView";

export default function SellerProductList() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [items, setItems] = useState<SellerProductListItem[] | undefined>(undefined);
  const [error, setError] = useState(false);
  const load = () => {
    setError(false);
    listMyProducts(token).then(setItems, () => setError(true));
  };
  useEffect(load, [token]);

  const openDiscount = (p: SellerProductListItem) =>
    router.push({ pathname: "/(seller)/products/discount", params: { id: p.id, price: String(p.priceKrw) } });

  if (error) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={load} /></Screen>;
  if (!items) return <Screen><ListSkeleton /></Screen>;
  return (
    <Screen>
      <Button label={t("seller.newProduct")} kind="glass" onPress={() => router.push("/(seller)/products/wizard")} />
      {items.length === 0 ? <Empty text={t("seller.noProducts")} /> : items.map((p, i) => {
        const status = productStatusView(p);
        return (
          <Animated.View key={p.id} entering={listEntering(i, reduced)}>
            <GlassCard>
              <Press onPress={() => openDiscount(p)} style={{ borderRadius: radius.md, gap: space.xs }}>
                <Txt variant="bodyLg">{p.title}</Txt>
                <Price krw={p.priceKrw} />
                <Txt variant="caption" dim>{t("seller.variantCount", { count: p.variants.length })}</Txt>
                <Txt variant="caption" tone={status.danger ? color.danger : undefined}>{t(status.labelKey)}</Txt>
                {status.note !== null ? <Txt variant="caption" dim>{status.note || t("seller.product.noReason")}</Txt> : null}
              </Press>
              <Button label={t("sellerDiscount.open")} kind="glass" onPress={() => openDiscount(p)} />
              <Button label={t("soldOut.title")} kind="glass" onPress={() => router.push({ pathname: "/(seller)/products/options", params: { id: p.id } })} />
              <Button label={t("seller.translation.title")} kind="glass" onPress={() => router.push({ pathname: "/(seller)/products/translation", params: { id: p.id } })} />
              {p.status === "TAKEN_DOWN" ? <Button label={t("sellerDeleted.viewReason")} kind="glass" onPress={() => router.push(`/(seller)/products/deleted/${encodeURIComponent(p.id)}`)} /> : null}
            </GlassCard>
          </Animated.View>
        );
      })}
    </Screen>
  );
}
