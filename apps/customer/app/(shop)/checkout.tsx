import { Button, Glass, GlassCard, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useRef, useState } from "react";
import { Platform, View } from "react-native";
import { createCheckout, newIdempotencyKey } from "../../src/api/commerce";
import { useCart } from "../../src/cart/CartProvider";
import { shippingFee } from "../../src/cart/math";
import { useT } from "../../src/i18n";
import { requestTossPayment } from "../../src/payment/toss";
import { useSession } from "../../src/session/SessionProvider";

/** Checkout: address pick is a placeholder until the address book screen lands (other workflow). */
export default function CheckoutScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { lines, total } = useCart();
  const [addressId] = useState<string | undefined>(undefined);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  // One key per checkout attempt: a double tap or retry reuses it, so the server returns the same order.
  const idemKey = useRef(newIdempotencyKey());
  const shipping = shippingFee(total);

  const pay = async () => {
    if (!token || !addressId || lines.length === 0) return;
    setBusy(true);
    setError(null);
    try {
      const checkout = await createCheckout(token, addressId, idemKey.current);
      await requestTossPayment(checkout.toss, Platform.OS);
    } catch (e) {
      setError(e instanceof Error && e.message === "NATIVE_UNSUPPORTED" ? t("order.nativePaymentPending") : t("order.checkoutError"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("order.checkout")}</Txt>
      <GlassCard>
        <Txt variant="bodyLg">{t("order.address")}</Txt>
        <Txt variant="caption" faint>{t("order.addressPlaceholder")}</Txt>
        <Button label={t("order.selectAddress")} kind="glass" disabled />
      </GlassCard>
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="summary">
        <Row label={t("shop.subtotal")} value={formatKrw(total)} />
        <Row label={t("shop.shipping")} value={shipping === 0 ? t("shop.freeShipping") : formatKrw(shipping)} />
        <Row label={t("shop.total")} value={formatKrw(total + shipping)} strong />
      </Glass>
      {error ? <Txt tone={color.danger} accessibilityRole="alert">{error}</Txt> : null}
      <Button
        label={busy ? t("order.paying") : t("order.payNow")}
        busy={busy}
        disabled={!addressId || lines.length === 0}
        onPress={() => void pay()}
      />
    </Screen>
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
