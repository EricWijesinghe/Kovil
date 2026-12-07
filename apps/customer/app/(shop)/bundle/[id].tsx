import { Failed, GlassCard, Loading, Price, Screen, Txt } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useT } from "../../../src/i18n";
import { getBundle } from "../../../src/newcomer/newcomerApi";
import { useNewcomerLoad } from "../../../src/newcomer/useNewcomerLoad";

/** Newcomer kit detail: what is inside, the kit price and whether the kit can be bought now. */
export default function BundleScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { t, locale } = useT();
  const q = useNewcomerLoad(() => getBundle(id ?? "", locale), [id, locale]);

  if (q.loading) return <Screen><Loading /></Screen>;
  if (q.error || !q.data) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} /></Screen>;
  const b = q.data;

  return (
    <Screen>
      <Txt variant="title">{b.title}</Txt>
      <Price krw={b.priceKrw} size="display" />
      <Txt variant="caption" dim>{b.units > 0 ? t("newcomer.bundle.inStock") : t("newcomer.bundle.soldOut")}</Txt>
      <GlassCard>
        <Txt variant="bodyLg">{t("newcomer.bundle.contents")}</Txt>
        {b.components.map((c) => (
          <Txt key={c.skuId} variant="body">
            {`${c.productTitle} · ${c.size}${c.color && c.color !== "-" ? ` · ${c.color}` : ""} × ${c.qty}`}
          </Txt>
        ))}
      </GlassCard>
    </Screen>
  );
}
