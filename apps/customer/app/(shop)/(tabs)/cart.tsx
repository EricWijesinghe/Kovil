import { Button, Failed, GlassCard, Press, Screen, Txt, color, formatKrw, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { CartOptionSheet } from "../../../src/cart/CartOptionSheet";
import { CartSellerGroup } from "../../../src/cart/CartSellerGroup";
import { useCart } from "../../../src/cart/CartProvider";
import { type CartLine } from "../../../src/cart/math";
import { groupCart, liveLines, pruneSelection, toggleSelectAll } from "../../../src/cart/selection";
import { RecentRail } from "../../../src/recent/RecentRail";
import { useSession } from "../../../src/session/SessionProvider";
import { useT } from "../../../src/i18n";
import { useLoginGate } from "../../../src/auth/LoginGate";

/** Guest cart is allowed; the account is only required at checkout (6A, FR-CUS-009/010). */
export default function CartScreen() {
  const { t } = useT();
  const { lines, sellers, failed, setQuantity, changeOption, reload } = useCart();
  const { me } = useSession();
  const { requireLogin } = useLoginGate();
  const [selected, setSelected] = useState<string[]>([]);
  const [editing, setEditing] = useState<CartLine | null>(null);
  if (failed) return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={() => void reload()} /></Screen>;
  // Prototype v1.3 c-cart-empty: centred text and a black Keep shopping action, then recently viewed.
  if (lines.length === 0) {
    return (
      <Screen>
        <View style={{ alignItems: "center", gap: space.md, paddingVertical: space.xxl }}>
          <Txt variant="bodyLg">{t("shop.emptyCart")}</Txt>
          <Button label={t("recent.keepShopping")} onPress={() => router.replace("/(shop)/(tabs)/home")} />
        </View>
        <RecentRail />
      </Screen>
    );
  }

  const chosen = pruneSelection(selected, lines);
  const live = liveLines(lines);
  const liveCount = live.reduce((n, l) => n + l.qty, 0);
  const itemsKrw = live.reduce((n, l) => n + l.unitKrw * l.qty, 0);
  const groups = groupCart(lines, sellers);
  const shipping = groups.reduce((n, g) => n + (g.shippingKrw ?? 0), 0);
  const hasSoldOut = lines.some((l) => l.soldOut);
  const canCheckout = liveCount > 0 && !hasSoldOut;
  const onQty = (key: string, qty: number) => void setQuantity(key, qty);
  const remove = (key: string) => void setQuantity(key, 0);
  const deleteSelected = () => {
    setSelected([]);
    void Promise.all(chosen.map((key) => setQuantity(key, 0)));
  };
  const checkout = () => {
    if (requireLogin("/(shop)/checkout", () => router.push("/(shop)/checkout"))) router.push("/(shop)/checkout");
  };

  return (
    <Screen>
      <Txt variant="title">{t("cart.title", { count: lines.reduce((n, l) => n + l.qty, 0) })}</Txt>
      <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
        <Press onPress={() => setSelected(toggleSelectAll(chosen, lines))} accessibilityRole="checkbox" accessibilityState={{ checked: chosen.length > 0 }} haptic={false}>
          <Txt variant="body">{t("cart.selectAll", { selected: chosen.length, total: live.length })}</Txt>
        </Press>
        <Press onPress={deleteSelected} accessibilityRole="button" accessibilityState={{ disabled: chosen.length === 0 }} disabled={chosen.length === 0} haptic={false}>
          <Txt variant="caption" tone={chosen.length === 0 ? color.textFaint : color.danger}>{t("cart.deleteSelected")}</Txt>
        </Press>
      </View>
      {groups.map((g) => (
        <CartSellerGroup
          key={g.id}
          name={g.name}
          subtotalKrw={g.subtotalKrw}
          shippingKrw={g.shippingKrw}
          freeShippingMinKrw={g.freeShippingMinKrw}
          lines={g.lines}
          selected={chosen}
          onToggle={(key) => setSelected(chosen.includes(key) ? chosen.filter((k) => k !== key) : [...chosen, key])}
          onQty={onQty}
          onRemove={remove}
          onOption={setEditing}
        />
      ))}
      <GlassCard>
        <Row label={t("cart.itemsCount", { count: liveCount })} value={formatKrw(itemsKrw)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} tone={shipping === 0 ? color.savings.text : undefined} />
        <Row label={t("cart.estimatedTotal")} value={formatKrw(itemsKrw + shipping)} strong />
      </GlassCard>
      {editing ? (
        <CartOptionSheet
          line={editing}
          onClose={() => setEditing(null)}
          onChoose={(next) => {
            void changeOption(editing, next);
            setEditing(null);
          }}
        />
      ) : null}
      {hasSoldOut ? <Txt variant="caption" tone={color.danger}>{t("cart.removeSoldOutFirst")}</Txt> : null}
      <Button
        label={me ? t("cart.checkoutCount", { count: liveCount }) : t("shop.signInToCheckout")}
        disabled={me ? !canCheckout : false}
        onPress={checkout}
      />
    </Screen>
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
