import { Button, Empty, Glass, GlassCard, Press, Price, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { View } from "react-native";
import { useCart } from "../../../src/cart/CartProvider";
import { shippingFee, type CartLine } from "../../../src/cart/math";
import { useSession } from "../../../src/session/SessionProvider";
import { useT } from "../../../src/i18n";

/** Guest cart is allowed; the account is only required at checkout (6A, FR-CUS-009/010). */
export default function CartScreen() {
  const { t } = useT();
  const { lines, total, setQuantity } = useCart();
  const { me } = useSession();
  const shipping = shippingFee(total);
  const checkout = () => {
    if (!me) router.push("/(auth)/sign-in");
    // shortcut: payment (Toss) is P3; checkout stops at the signed-in state until ADR-031 flow lands.
  };
  if (lines.length === 0) return <Screen><Empty text={t("shop.emptyCart")} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("shop.cart")}</Txt>
      {lines.map((l) => <LineRow key={l.key} line={l} onQty={(q) => setQuantity(l.key, q)} />)}
      <GlassCard strong>
        <Row label={t("shop.subtotal")} value={formatKrw(total)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} />
        <Row label={t("shop.total")} value={formatKrw(total + shipping)} strong />
        <Txt variant="caption" faint>{t("shop.freeShippingNote", { amount: formatKrw(50000) })}</Txt>
      </GlassCard>
      <Button label={me ? t("shop.checkoutSoon") : t("shop.signInToCheckout")} onPress={checkout} />
    </Screen>
  );
}

function LineRow({ line, onQty }: { line: CartLine; onQty: (q: number) => void }) {
  const { t } = useT();
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      <Txt numberOfLines={2}>{line.title}</Txt>
      <Txt variant="caption" dim>{line.variantLabel}</Txt>
      <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
        <View style={{ flexDirection: "row", alignItems: "center", gap: space.md }}>
          <Press onPress={() => onQty(line.qty - 1)} accessibilityLabel={t("shop.decrease")} haptic={false}>
            <Txt variant="bodyLg" style={{ minWidth: 36, textAlign: "center" }}>−</Txt>
          </Press>
          <Txt variant="bodyLg" accessibilityLabel={t("shop.qty", { count: line.qty })}>{line.qty}</Txt>
          <Press onPress={() => onQty(line.qty + 1)} accessibilityLabel={t("shop.increase")} haptic={false} disabled={line.qty >= line.stock}>
            <Txt variant="bodyLg" tone={line.qty >= line.stock ? color.textFaint : color.text} style={{ minWidth: 36, textAlign: "center" }}>+</Txt>
          </Press>
        </View>
        <Price krw={line.unitKrw * line.qty} />
      </View>
    </Glass>
  );
}

function Row({ label, value, strong }: { label: string; value: string; strong?: boolean }) {
  return (
    <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
      <Txt dim={!strong} variant={strong ? "bodyLg" : "body"}>{label}</Txt>
      <Txt variant={strong ? "bodyLg" : "body"}>{value}</Txt>
    </View>
  );
}
