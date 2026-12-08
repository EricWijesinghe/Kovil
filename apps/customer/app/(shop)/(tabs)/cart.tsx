import { Button, Empty, Failed, Glass, GlassCard, ListSkeleton, Press, Price, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { View } from "react-native";
import { useCart } from "../../../src/cart/CartProvider";
import { groupBySeller, isSoldOut, purchasableSubtotal, type CartLine, type SellerGroup } from "../../../src/cart/math";
import type { CartSeller } from "../../../src/api/commerceTypes";
import { RecentRail } from "../../../src/recent/RecentRail";
import { useSession } from "../../../src/session/SessionProvider";
import { useT } from "../../../src/i18n";

/** Guest cart is allowed; the account is only required at checkout (6A, FR-CUS-009/010). */
export default function CartScreen() {
  const { t } = useT();
  const { lines, sellers, failed, loading, setQuantity, reload } = useCart();
  const { me } = useSession();
  const groups = groupBySeller(lines);
  const subtotal = purchasableSubtotal(lines);
  const shipping = groups.reduce((sum, g) => sum + g.shipping, 0);
  const checkout = () => {
    if (!me) router.push("/(auth)/sign-in");
    else router.push("/(shop)/checkout");
  };
  if (failed) return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={() => void reload()} /></Screen>;
  if (loading && lines.length === 0) return <Screen><ListSkeleton /></Screen>;
  if (lines.length === 0) {
    return (
      <Screen>
        <Empty icon="bag" text={t("shop.emptyCart")} />
        <Button label={t("recent.keepShopping")} onPress={() => router.replace("/(shop)/(tabs)")} />
        <RecentRail title={t("recent.title")} />
      </Screen>
    );
  }
  return (
    <Screen>
      <Txt variant="title">{t("shop.cart")}</Txt>
      {groups.map((g) => (
        <SellerSection key={g.sellerId ?? "local"} group={g} seller={sellers.find((s) => s.sellerId === g.sellerId)} onQty={setQuantity} />
      ))}
      <GlassCard>
        <Row label={t("shop.subtotal")} value={formatKrw(subtotal)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} tone={shipping === 0 ? color.savings.text : undefined} />
        <Row label={t("shop.total")} value={formatKrw(subtotal + shipping)} strong />
        <Txt variant="caption" faint>{t("shop.freeShippingNote", { amount: formatKrw(50000) })}</Txt>
      </GlassCard>
      <Button label={me ? t("order.checkout") : t("shop.signInToCheckout")} onPress={checkout} />
    </Screen>
  );
}

function SellerSection({ group, seller, onQty }: { group: SellerGroup; seller: CartSeller | undefined; onQty: (key: string, qty: number) => Promise<void> }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.sm }}>
      {seller ? <Txt variant="bodyLg">{seller.identity.name}</Txt> : null}
      {group.lines.map((l) => <LineRow key={l.key} line={l} onQty={(q) => void onQty(l.key, q)} />)}
      {group.shipping > 0 ? <FreeShipProgress remaining={group.remainingForFree} pct={group.progressPct} /> : null}
      {group.subtotal > 0 ? <Row label={t("shop.shipping")} value={group.shipping === 0 ? t("shop.freeShipping") : formatKrw(group.shipping)} /> : null}
    </View>
  );
}

function FreeShipProgress({ remaining, pct }: { remaining: number; pct: number }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.xs }}>
      <Txt variant="caption" dim>{t("shop.freeShipRemaining", { amount: formatKrw(remaining) })}</Txt>
      <View
        accessibilityRole="progressbar"
        accessibilityValue={{ min: 0, max: 100, now: pct }}
        style={{ height: 6, borderRadius: 3, backgroundColor: color.glassBorder, overflow: "hidden" }}
      >
        <View style={{ width: `${pct}%`, height: 6, backgroundColor: color.savings.text }} />
      </View>
    </View>
  );
}

function LineRow({ line, onQty }: { line: CartLine; onQty: (q: number) => void }) {
  const { t } = useT();
  const soldOut = isSoldOut(line);
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      <Txt numberOfLines={2}>{line.title}</Txt>
      <Txt variant="caption" dim>{line.variantLabel}</Txt>
      {soldOut ? <Txt variant="caption" tone={color.danger}>{t("shop.soldOut")}</Txt> : null}
      <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
        <View style={{ flexDirection: "row", alignItems: "center", gap: space.md }}>
          <Press onPress={() => onQty(line.qty - 1)} accessibilityLabel={t("shop.decrease")} accessibilityRole="button" haptic={false}>
            <Txt variant="bodyLg" style={{ minWidth: 36, textAlign: "center" }}>−</Txt>
          </Press>
          <Txt variant="bodyLg" accessibilityLabel={t("shop.qty", { count: line.qty })}>{line.qty}</Txt>
          <Press onPress={() => onQty(line.qty + 1)} accessibilityLabel={t("shop.increase")} accessibilityRole="button" haptic={false} disabled={line.qty >= line.stock}>
            <Txt variant="bodyLg" tone={line.qty >= line.stock ? color.textFaint : color.text} style={{ minWidth: 36, textAlign: "center" }}>+</Txt>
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
