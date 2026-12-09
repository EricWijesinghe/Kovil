import { Button, GlassCard, Screen, Txt } from "@kovil/ui";
import { router, type Href } from "expo-router";
import { useT } from "../../i18n";
import { SELLER_NAV } from "../shell/nav";
import { WarningAlert } from "../WarningAlert";

/** Seller center home: the same groups as the sidebar, so narrow screens reach every section (FR-SEL-008/009). */
export default function SellerDashboard() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title">{t("seller.dashboard")}</Txt>
      <WarningAlert />
      {SELLER_NAV.map((group) => (
        <GlassCard key={group.titleKey}>
          <Txt variant="caption" dim>{t(group.titleKey)}</Txt>
          {group.items.map((item) => (
            <Button
              key={item.path || "home"}
              label={t(item.labelKey)}
              kind="glass"
              onPress={() => router.navigate((item.path ? `/(seller)/${item.path}` : "/(seller)") as Href)}
            />
          ))}
        </GlassCard>
      ))}
    </Screen>
  );
}
