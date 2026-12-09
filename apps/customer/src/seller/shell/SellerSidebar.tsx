import { Press, Txt } from "@kovil/ui";
import { router, type Href } from "expo-router";
import { ScrollView, StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { activeSellerNavPath, SELLER_NAV } from "./nav";

/** Left navigation for the seller center on wide screens. Groups follow the prototype (1 setup to 5 revenue). */
export function SellerSidebar({ segments }: { readonly segments: readonly string[] }) {
  const { t } = useT();
  const active = activeSellerNavPath(segments);
  return (
    <ScrollView style={styles.side} contentContainerStyle={styles.content} accessibilityRole="menu">
      {SELLER_NAV.map((group) => (
        <View key={group.titleKey} style={styles.group}>
          <Txt variant="caption" dim>{t(group.titleKey)}</Txt>
          {group.items.map((item) => {
            const isActive = item.path === active;
            return (
              <Press
                key={item.path || "home"}
                accessibilityRole="menuitem"
                accessibilityState={{ selected: isActive }}
                onPress={() => router.navigate((item.path ? `/(seller)/${item.path}` : "/(seller)") as Href)}
                style={[styles.item, isActive && styles.itemActive]}
              >
                <Txt variant="body" tone={SIDEBAR_INK}>{t(item.labelKey)}</Txt>
              </Press>
            );
          })}
        </View>
      ))}
    </ScrollView>
  );
}

// Console rule: white surfaces, #111 text, pink (#FF3E8A) accent only (ADR-030 rev.7).
const SIDEBAR_INK = "#111111";
const SIDEBAR_PINK = "#FF3E8A";

const styles = StyleSheet.create({
  side: { width: 240, flexGrow: 0, backgroundColor: "#FFFFFF", borderEndWidth: StyleSheet.hairlineWidth, borderEndColor: "#EEEEEE" },
  content: { paddingVertical: 24, paddingHorizontal: 16, gap: 20 },
  group: { gap: 4 },
  item: { paddingVertical: 8, paddingHorizontal: 12, borderRadius: 10, borderStartWidth: 3, borderStartColor: "transparent" },
  itemActive: { borderStartColor: SIDEBAR_PINK },
});
