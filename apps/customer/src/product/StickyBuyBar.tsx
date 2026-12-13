import { Button, color, Press, space, Txt } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useT } from "../i18n";

/**
 * Bottom bar (prototype c-product .bb): white full-width dock on a hairline. Heart with its count, Ask, then the
 * black Buy now that opens the option sheet. When every option is sold out, `soldOut` replaces Buy now with the
 * restock action (c-product-soldout). No float, glass or shadow.
 */
export function StickyBuyBar({ heart, onAsk, onBuyNow, soldOut }: {
  /** Wishlist heart with its count. */
  heart: ReactNode;
  onAsk: () => void;
  onBuyNow: () => void;
  /** Restock action shown instead of Buy now when all options are sold out. */
  soldOut?: ReactNode;
}) {
  const { t } = useT();
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]} pointerEvents="box-none">
      <View style={styles.bar}>
        {heart}
        <Press onPress={onAsk} accessibilityRole="button" accessibilityLabel={t("pdpx.ask")} style={styles.ask}>
          <Ionicons name="chatbubble-ellipses-outline" size={22} color={color.text} />
          <Txt variant="caption" tone={color.text}>{t("pdpx.ask")}</Txt>
        </Press>
        <View style={styles.cta}>{soldOut ?? <Button label={t("c.buyNow")} onPress={onBuyNow} />}</View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  dock: { position: "absolute", start: 0, end: 0, bottom: 0 },
  bar: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.sm,
    paddingHorizontal: space.lg,
    paddingTop: space.sm,
    backgroundColor: color.light.bg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: color.line,
  },
  ask: { minWidth: 44, height: 44, alignItems: "center", justifyContent: "center" },
  cta: { flex: 1 },
});
