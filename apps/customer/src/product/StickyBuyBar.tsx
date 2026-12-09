import { Button, Icon, Press, Txt, color, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { HeartButton } from "../likes/HeartButton";
import { useT } from "../i18n";

/** Bottom bar: wishlist (count) · Ask · black Buy now. No price here; the price sits in the product info. */
export function StickyBuyBar({ productId, token, soldOut, onAsk, onBuyNow }: {
  productId: string; token: string | undefined; soldOut: boolean; onAsk: () => void; onBuyNow: () => void;
}) {
  const { t } = useT();
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]}>
      <HeartButton productId={productId} token={token} soldOut={soldOut} />
      <Press onPress={onAsk} accessibilityRole="button" accessibilityLabel={t("shop.ask")} style={styles.ask}>
        <Icon name="chat" size={20} color={color.text} />
        <Txt variant="caption">{t("shop.ask")}</Txt>
      </Press>
      <Button label={t("shop.buyNow")} onPress={onBuyNow} style={styles.buy} />
    </View>
  );
}

const styles = StyleSheet.create({
  dock: {
    flexDirection: "row", alignItems: "center", gap: space.sm, paddingHorizontal: space.lg, paddingTop: space.sm,
    backgroundColor: color.light.bg, borderTopWidth: 1, borderTopColor: color.line,
  },
  ask: { alignItems: "center", paddingHorizontal: space.sm, gap: space.xs / 2 },
  buy: { flex: 1 },
});
