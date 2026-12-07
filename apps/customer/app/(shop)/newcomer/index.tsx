import { GlassCard, Failed, Loading, Press, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../../../src/i18n";
import { listNeeds } from "../../../src/newcomer/newcomerApi";
import { useNewcomerLoad } from "../../../src/newcomer/useNewcomerLoad";

/** Newcomer hub: shop by need (first week, kitchen, bathroom, SIM and bank). */
export default function NewcomerHubScreen() {
  const { t, locale } = useT();
  const q = useNewcomerLoad(() => listNeeds(locale), [locale]);

  if (q.loading) return <Screen><Loading /></Screen>;
  if (q.error || !q.data) return <Screen><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} /></Screen>;

  return (
    <Screen>
      <Txt variant="title">{t("newcomer.hub.title")}</Txt>
      <Txt dim>{t("newcomer.hub.subtitle")}</Txt>
      {q.data.items.map((need) => (
        <Press key={need.slug} accessibilityRole="button" onPress={() => router.push(`/newcomer/${need.slug}`)}>
          <GlassCard>
            <Txt variant="bodyLg">{need.name}</Txt>
            <Txt variant="caption" dim>{t(`newcomer.need.${need.slug}`)}</Txt>
          </GlassCard>
        </Press>
      ))}
    </Screen>
  );
}
