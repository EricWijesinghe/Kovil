import { Button, color, formatKrw, Price, Press, space, Txt } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useT } from "../i18n";
import { shippingEstimate } from "./shippingEstimate";

export interface BuyState { canBuy: boolean }

/**
 * Bottom bar (prototype v1.3 .bb): white full-width dock on a hairline. Heart and Ask on the left, price and
 * shipping estimate, then the black Buy now action. No float, glass or shadow.
 */
export function StickyBuyBar({ priceKrw, compareAtKrw, shippingKrw, state, onBuyNow, heart, onAsk }: {
  priceKrw: number;
  compareAtKrw?: number | undefined;
  shippingKrw: number;
  state: BuyState;
  onBuyNow: () => void;
  /** Wishlist heart with its count. */
  heart: ReactNode;
  onAsk: () => void;
}) {
  const { t } = useT();
  const insets = useSafeAreaInsets();
  const ship = shippingEstimate(shippingKrw);
  return (
    <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]} pointerEvents="box-none">
      <View style={styles.bar}>
        {heart}
        <Press onPress={onAsk} accessibilityRole="button" accessibilityLabel={t("qna.ask")} style={styles.ask}>
          <Ionicons name="chatbubble-ellipses-outline" size={22} color={color.text} />
        </Press>
        <View style={styles.price}>
          <Price krw={priceKrw} compareAtKrw={compareAtKrw} />
          <Txt variant="caption" dim style={styles.ship} numberOfLines={1} accessibilityLabel={t("shop.shipEstimateA11y", { min: ship.days.min, max: ship.days.max })}>
            {ship.free ? t("shop.shipFree") : t("shop.shipFee", { amount: formatKrw(ship.feeKrw) })} · {t("shop.shipDays", { min: ship.days.min, max: ship.days.max })}
          </Txt>
        </View>
        <Button label={t("c.buyNow")} onPress={onBuyNow} disabled={!state.canBuy} />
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
  ask: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  price: { flex: 1 },
  ship: { marginTop: space.xs / 2 },
});
