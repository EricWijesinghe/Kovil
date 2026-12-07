import { Empty, Failed, GlassCard, Loading, Press, Price, Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useT } from "../../../src/i18n";
import { getNeed } from "../../../src/newcomer/newcomerApi";
import { useNewcomerLoad } from "../../../src/newcomer/useNewcomerLoad";

/** One need: its categories and the LIVE newcomer kits that serve it. */
export default function NewcomerNeedScreen() {
  const { need } = useLocalSearchParams<{ need: string }>();
  const { t, locale } = useT();
  const q = useNewcomerLoad(() => getNeed(need ?? "", locale), [need, locale]);

  if (q.loading) return <Screen><Loading /></Screen>;
  if (q.error || !q.data) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} /></Screen>;
  const d = q.data;

  return (
    <Screen>
      <Txt variant="title">{d.name}</Txt>
      {d.categories.length > 0 && (
        <GlassCard>
          <Txt variant="bodyLg">{t("newcomer.need.categories")}</Txt>
          {d.categories.map((c) => <Txt key={c.id} variant="body" dim>{c.name}</Txt>)}
        </GlassCard>
      )}
      <Txt variant="bodyLg">{t("newcomer.need.kits")}</Txt>
      {d.bundles.length === 0 && <Empty text={t(need === "sim-bank" ? "newcomer.need.simBankPending" : "newcomer.need.noKits")} />}
      {d.bundles.map((b) => (
        <Press key={b.id} accessibilityRole="button" onPress={() => router.push(`/bundle/${b.id}`)}>
          <GlassCard>
            <Txt variant="bodyLg">{b.title}</Txt>
            <Price krw={b.priceKrw} />
            <Txt variant="caption" dim>{b.units > 0 ? t("newcomer.bundle.inStock") : t("newcomer.bundle.soldOut")}</Txt>
          </GlassCard>
        </Press>
      ))}
    </Screen>
  );
}
