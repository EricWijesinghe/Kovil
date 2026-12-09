import { Ionicons } from "@expo/vector-icons";
import { addBumpScale, Button, color, formatKrw, Icon, Press, Price, SPRING_PRESETS, Txt, space } from "@kovil/ui";
import { useEffect, type ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSequence, withSpring } from "react-native-reanimated";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useT } from "../i18n";
import { shippingEstimate } from "./shippingEstimate";

export interface BuyState { canBuy: boolean; added: boolean; soldOut: boolean }

/** Bottom bar (prototype v1.3 .bb): full-width white bar on a hairline, price left, black add-to-cart right. No float, glass or shadow. */
export function StickyBuyBar({ priceKrw, compareAtKrw, shippingKrw, state, onAdd, heart, onAsk }: {
  priceKrw: number;
  compareAtKrw?: number | undefined;
  shippingKrw: number;
  state: BuyState;
  onAdd: () => void;
  /** Wishlist heart (prototype .bb: heart with count, Ask, then the primary action). */
  heart: ReactNode;
  onAsk: () => void;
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
  const ship = shippingEstimate(shippingKrw);
  const label = state.added ? t("shop.added") : state.soldOut ? t("shop.soldOut") : t("shop.addToCart");
  return (
    <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]} pointerEvents="box-none">
      <View style={styles.bar}>
        {heart}
        <Press onPress={onAsk} accessibilityRole="button" accessibilityLabel={t("qna.ask")} style={styles.ask}>
          <Ionicons name="chatbubble-ellipses-outline" size={22} color={color.text} />
        </Press>
        <View style={{ flex: 1 }}>
          <Price krw={priceKrw} compareAtKrw={compareAtKrw} />
          <Txt variant="caption" dim style={styles.ship} numberOfLines={1} accessibilityLabel={t("shop.shipEstimateA11y", { min: ship.days.min, max: ship.days.max })}>
            {ship.free ? t("shop.shipFree") : t("shop.shipFee", { amount: formatKrw(ship.feeKrw) })} · {t("shop.shipDays", { min: ship.days.min, max: ship.days.max })}
          </Txt>
        </View>
        <Animated.View style={bumpStyle}>
          <Button label={label} onPress={onAdd} disabled={!state.canBuy} leading={<BagGlyph filled={state.added} />} />
        </Animated.View>
      </View>
    </View>
  );
}

/** Bag glyph, filled once the item is added. */
function BagGlyph({ filled }: { filled: boolean }) {
  return (
    <View style={styles.glyph}>
      <Icon name="bag" size={20} color={color.action.onBg} filled={filled} />
    </View>
  );
}

const styles = StyleSheet.create({
  glyph: { width: 20, height: 20 },
  ask: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  dock: { position: "absolute", start: 0, end: 0, bottom: 0 },
  ship: { marginTop: space.xs / 2 },
  bar: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.md,
    paddingHorizontal: space.lg,
    paddingTop: space.sm,
    backgroundColor: color.light.bg,
    borderTopWidth: StyleSheet.hairlineWidth,
    borderTopColor: color.line,
  },
});
