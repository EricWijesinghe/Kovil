import { color, GlassCard, Press, space, Txt } from "@kovil/ui";
import { router, type Href } from "expo-router";
import { ScrollView, StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { useSellerPhase2 } from "../mode/useSellerPhase2";
import { activeSellerNavPath, visibleSellerNav } from "./nav";

/**
 * The views that render the seller nav model (labels include seller money keys). Kept in one module that is only
 * ever loaded with import(), by SellerShell and by the home menu, so Metro emits it as a single seller chunk
 * instead of moving it into the shared web chunk (check-web-bundle-budget).
 */

/** Left navigation for the seller center on wide screens. Groups follow the prototype (1 setup to 5 revenue). */
export function SellerSidebar({ segments }: { readonly segments: readonly string[] }) {
  const { t } = useT();
  const nav = visibleSellerNav(useSellerPhase2());
  const active = activeSellerNavPath(segments, nav);
  return (
    <ScrollView style={styles.side} contentContainerStyle={styles.content} accessibilityRole="menu">
      {nav.map((group) => (
        <View key={group.titleKey} style={styles.group}>
          <Txt variant="caption" dim>{t(group.titleKey)}</Txt>
          {group.items.map((item) => {
            const isActive = item.path === active;
            return (
              <Press
                key={item.path || "home"}
                accessibilityRole="menuitem"
                accessibilityState={{ selected: isActive }}
                onPress={() => router.navigate((item.path ? `/seller/${item.path}` : "/seller") as Href)}
                style={[styles.item, isActive && styles.itemActive]}
              >
                <Txt variant="body" tone={color.ink}>{t(item.labelKey)}</Txt>
              </Press>
            );
          })}
        </View>
      ))}
    </ScrollView>
  );
}

/** Every seller section, grouped like the PC sidebar, so narrow screens reach all of it (FR-SEL-008/009). */
export function SellerMenu() {
  const { t } = useT();
  const nav = visibleSellerNav(useSellerPhase2());
  return (
    <>
      <Txt variant="bodyLg">{t("sellerMode.today.menu")}</Txt>
      {nav.map((group) => (
        <GlassCard key={group.titleKey}>
          <Txt variant="caption" dim>{t(group.titleKey)}</Txt>
          {group.items
            .filter((item) => item.path !== "")
            .map((item) => (
              <Press
                key={item.path}
                accessibilityRole="link"
                onPress={() => router.navigate(`/seller/${item.path}` as Href)}
                style={styles.menuRow}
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
  menuRow: { paddingVertical: space.sm },
  side: { width: 240, flexGrow: 0, backgroundColor: color.light.bg, borderEndWidth: StyleSheet.hairlineWidth, borderEndColor: color.line },
  content: { paddingVertical: 24, paddingHorizontal: 16, gap: 20 },
  group: { gap: 4 },
  item: { paddingVertical: 8, paddingHorizontal: 12, borderRadius: 10, borderStartWidth: 3, borderStartColor: "transparent" },
  itemActive: { borderStartColor: color.brand.bg },
});
