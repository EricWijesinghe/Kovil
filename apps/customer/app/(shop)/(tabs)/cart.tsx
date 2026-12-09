import { Button, Empty, Failed, Glass, GlassCard, Press, Price, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { CartOptionSheet, type OptionChoice } from "../../../src/cart/CartOptionSheet";
import { useCart } from "../../../src/cart/CartProvider";
import { shippingFee, type CartLine } from "../../../src/cart/math";
import { RecentRail } from "../../../src/recent/RecentRail";
import { useSession } from "../../../src/session/SessionProvider";
import { useT } from "../../../src/i18n";
import { useLoginGate } from "../../../src/auth/LoginSheet";

/** Guest cart is allowed; the account is only required at checkout (6A, FR-CUS-009/010). */
export default function CartScreen() {
  const { t } = useT();
  const { lines, total, failed, setQuantity, changeOption, reload } = useCart();
  const { me } = useSession();
  const requireLogin = useLoginGate();
  const [editing, setEditing] = useState<CartLine | null>(null);
  const shipping = shippingFee(total);
  const checkout = () => {
    if (!me) requireLogin("/(shop)/checkout");
    else router.push("/(shop)/checkout");
  };
  if (failed) return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={() => void reload()} /></Screen>;
  if (lines.length === 0) return <Screen><Empty icon="bag" text={t("shop.emptyCart")} /><RecentRail /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("shop.cart")}</Txt>
      {lines.map((l) => <LineRow key={l.key} line={l} onQty={(q) => void setQuantity(l.key, q)} onOption={() => setEditing(l)} />)}
      {editing ? (
        <CartOptionSheet
          line={editing}
          onClose={() => setEditing(null)}
          onChoose={(next: OptionChoice) => {
            void changeOption(editing, next);
            setEditing(null);
          }}
        />
      ) : null}
      <GlassCard>
        <Row label={t("shop.subtotal")} value={formatKrw(total)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} tone={shipping === 0 ? color.savings.text : undefined} />
        <Row label={t("shop.total")} value={formatKrw(total + shipping)} strong />
        <Txt variant="caption" faint>{t("shop.freeShippingNote", { amount: formatKrw(50000) })}</Txt>
      </GlassCard>
      <Button label={me ? t("order.checkout") : t("shop.signInToCheckout")} onPress={checkout} />
    </Screen>
  );
}

function LineRow({ line, onQty, onOption }: { line: CartLine; onQty: (q: number) => void; onOption: () => void }) {
  const { t } = useT();
  const soldOut = line.stock <= 0;
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      <Txt numberOfLines={2}>{line.title}</Txt>
      <Txt variant="caption" dim>{line.variantLabel}</Txt>
      {soldOut ? <Txt variant="caption" tone={color.danger}>{t("shop.soldOut")}</Txt> : null}
      <Press onPress={onOption} accessibilityRole="button" accessibilityLabel={t("shop.changeOption")} haptic={false}>
        <Txt variant="caption" tone={color.trust.text}>{t("shop.changeOption")}</Txt>
      </Press>
      <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
        <View style={{ flexDirection: "row", alignItems: "center", gap: space.md }}>
          <Press onPress={() => onQty(line.qty - 1)} accessibilityLabel={t("shop.decrease")} accessibilityRole="button" haptic={false}>
            <Txt variant="bodyLg" style={{ minWidth: 36, textAlign: "center" }}>−</Txt>
          </Press>
          <Txt variant="bodyLg" accessibilityLabel={t("shop.qty", { count: line.qty })}>{line.qty}</Txt>
          <Press onPress={() => onQty(line.qty + 1)} accessibilityLabel={t("shop.increase")} accessibilityRole="button" haptic={false} disabled={soldOut || line.qty >= line.stock}>
            <Txt variant="bodyLg" tone={soldOut || line.qty >= line.stock ? color.textFaint : color.text} style={{ minWidth: 36, textAlign: "center" }}>+</Txt>
          </Press>
        </View>
        <Price krw={line.unitKrw * line.qty} />
      </View>
    </Glass>
  );
}

function Row({ label, value, strong, tone }: { label: string; value: string; strong?: boolean; tone?: string | undefined }) {
  return (
    <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
      <Txt dim={!strong} variant={strong ? "bodyLg" : "body"}>{label}</Txt>
      <Txt variant={strong ? "bodyLg" : "body"} tone={tone}>{value}</Txt>
    </View>
  );
}
