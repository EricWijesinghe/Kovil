import { Button, Empty, Failed, GlassCard, Loading, Price, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { listMyProducts } from "../../../src/api/catalog";
import type { Product } from "../../../src/api/types";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

export default function SellerProductList() {
  const { t } = useT();
  const { token } = useSession();
  const [items, setItems] = useState<Product[] | undefined>(undefined);
  const [error, setError] = useState(false);
  const load = () => {
    setError(false);
    listMyProducts(token).then(setItems, () => setError(true));
  };
  useEffect(load, [token]);

  if (error) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={load} /></Screen>;
  if (!items) return <Screen><Loading /></Screen>;
  return (
    <Screen>
      <Button label={t("seller.newProduct")} kind="glass" onPress={() => router.push("/(seller)/products/wizard")} />
      {items.length === 0 ? <Empty text={t("seller.noProducts")} /> : items.map((p) => (
        <GlassCard key={p.id}>
          <Txt variant="bodyLg">{p.title}</Txt>
          <Price krw={p.priceKrw} />
          <Txt variant="caption" dim>{t("seller.variantCount", { count: p.variants.length })}</Txt>
        </GlassCard>
      ))}
    </Screen>
  );
}
