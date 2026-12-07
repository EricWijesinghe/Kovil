import { Button, GlassCard, Screen, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../../src/i18n";

/** Seller dashboard: entry points only until order and settlement APIs exist (FR-SEL-008/009). */
export default function SellerDashboard() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title">{t("seller.dashboard")}</Txt>
      <GlassCard>
        <Button label={t("seller.products")} onPress={() => router.push("/(seller)/products")} />
        <Button label={t("seller.newProduct")} kind="glass" onPress={() => router.push("/(seller)/products/new")} />
        <Txt variant="caption" faint style={{ marginTop: space.sm }}>{t("seller.settlementSoon")}</Txt>
      </GlassCard>
    </Screen>
  );
}
