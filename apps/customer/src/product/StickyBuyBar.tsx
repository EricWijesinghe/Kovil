import { addBumpScale, Button, color, formatKrw, Glass, Icon, LiquidFill, Price, SPRING_PRESETS, Txt, radius, space } from "@kovil/ui";
import { useEffect } from "react";
import { StyleSheet, View } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSequence, withSpring } from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useT } from "../i18n";
import { shippingEstimate } from "./shippingEstimate";

export interface BuyState { canBuy: boolean; added: boolean; soldOut: boolean }

/** Bottom bar: price, shipping estimate, Ask seller (C-31), add-to-cart. Stays visible while scrolling the page. */
export function StickyBuyBar({ priceKrw, compareAtKrw, state, onAdd, onAsk }: {
  priceKrw: number; compareAtKrw?: number | undefined; state: BuyState; onAdd: () => void; onAsk?: (() => void) | undefined;
}) {
  const { t } = useT();
  const insets = useSafeAreaInsets();
  const reduced = useReducedMotion();
  const bump = useSharedValue(1);
  const bumpStyle = useAnimatedStyle(() => ({ transform: [{ scale: bump.value }] }));
  // Swell on add, then a bouncy settle; reduced motion keeps the target at 1 so nothing moves.
  useEffect(() => {
    if (!state.added) return;
    bump.value = withSequence(withSpring(addBumpScale(true, !!reduced), SPRING_PRESETS.snappy), withSpring(1, SPRING_PRESETS.bouncy));
  }, [state.added, reduced, bump]);
  const ship = shippingEstimate(priceKrw);
  const label = state.added ? t("shop.added") : state.soldOut ? t("shop.soldOut") : t("shop.addToCart");
  return (
    <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]} pointerEvents="box-none">
      <Glass radius={radius.pill} style={styles.bar}>
        <View style={{ flex: 1 }}>
          <Price krw={priceKrw} compareAtKrw={compareAtKrw} />
          <Txt variant="caption" dim style={styles.ship} numberOfLines={1} accessibilityLabel={t("shop.shipEstimateA11y", { min: ship.days.min, max: ship.days.max })}>
            {ship.free ? t("shop.shipFree") : t("shop.shipFee", { amount: formatKrw(ship.feeKrw) })} · {t("shop.shipDays", { min: ship.days.min, max: ship.days.max })}
          </Txt>
        </View>
        {onAsk ? <Button kind="glass" label={t("chat.ask")} icon="chatbubble-outline" onPress={onAsk} /> : null}
        <Animated.View style={bumpStyle}>
          <Button label={label} onPress={onAdd} disabled={!state.canBuy} leading={<BagGlyph filled={state.added} />} />
        </Animated.View>
      </Glass>
    </View>
  );
}

/** Bag outline with a liquid fill that rises to full when the item is added. */
function BagGlyph({ filled }: { filled: boolean }) {
  return (
    <View style={styles.glyph}>
      <LiquidFill level={filled ? 1 : 0} shape="bag" size={20} color={color.action.onBg} style={styles.fill} />
      <Icon name="bag" size={20} color={color.action.onBg} />
    </View>
  );
}

const styles = StyleSheet.create({
  glyph: { width: 20, height: 20 },
  fill: { position: "absolute", start: 0, top: 0 },
  dock: { position: "absolute", start: space.lg, end: space.lg, bottom: 0, alignItems: "center" },
  ship: { marginTop: space.xs / 2 },
  bar: { flexDirection: "row", alignItems: "center", gap: space.md, paddingStart: space.lg, padding: space.sm, width: "100%", maxWidth: 560 },
});
