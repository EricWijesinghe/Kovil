import { GlassCard, Press, Txt, color, space } from "@kovil/ui";
import { router, type Href } from "expo-router";
import { StyleSheet } from "react-native";
import { useT } from "../../i18n";
import { SELLER_NAV } from "../shell/nav";

/** Every seller section, grouped like the PC sidebar, so narrow screens reach all of it (FR-SEL-008/009). */
export function SellerMenu() {
  const { t } = useT();
  return (
    <>
      <Txt variant="bodyLg">{t("sellerMode.today.menu")}</Txt>
      {SELLER_NAV.map((group) => (
        <GlassCard key={group.titleKey}>
          <Txt variant="caption" dim>{t(group.titleKey)}</Txt>
          {group.items
            .filter((item) => item.path !== "")
            .map((item) => (
              <Press
                key={item.path}
                accessibilityRole="link"
                onPress={() => router.navigate(`/seller/${item.path}` as Href)}
                style={styles.row}
              >
                <Txt variant="body" tone={color.ink}>{t(item.labelKey)}</Txt>
              </Press>
            ))}
        </GlassCard>
      ))}
    </>
  );
}

const styles = StyleSheet.create({
  row: { paddingVertical: space.sm },
});
