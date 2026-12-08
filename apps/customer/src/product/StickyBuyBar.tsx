import { Button, color, formatKrw, Glass, Icon, LiquidFill, Price, Txt, radius, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { useT } from "../i18n";
import { shippingEstimate } from "./shippingEstimate";

export interface BuyState { canBuy: boolean; added: boolean; soldOut: boolean }

/** Bottom bar: price, shipping estimate, add-to-cart. Stays visible while scrolling the page. */
export function StickyBuyBar({ priceKrw, compareAtKrw, state, onAdd }: { priceKrw: number; compareAtKrw?: number | undefined; state: BuyState; onAdd: () => void }) {
  const { t } = useT();
  const insets = useSafeAreaInsets();
  const ship = shippingEstimate(priceKrw);
  const label = state.added ? t("shop.added") : state.soldOut ? t("shop.soldOut") : t("shop.addToCart");
  return (
    <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]} pointerEvents="box-none">
      <Glass radius={radius.pill} strong style={styles.bar}>
        <View style={{ flex: 1 }}>
          <Price krw={priceKrw} compareAtKrw={compareAtKrw} />
          <Txt variant="caption" dim tone={ship.free ? color.savings.text : undefined} style={styles.ship} numberOfLines={1} accessibilityLabel={t("shop.shipEstimateA11y", { min: ship.days.min, max: ship.days.max })}>
            {ship.free ? t("shop.shipFree") : t("shop.shipFee", { amount: formatKrw(ship.feeKrw) })} · {t("shop.shipDays", { min: ship.days.min, max: ship.days.max })}
          </Txt>
        </View>
        <Button label={label} onPress={onAdd} disabled={!state.canBuy} leading={<BagGlyph filled={state.added} />} />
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
