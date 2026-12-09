import { Button, Icon, Screen, Txt, color, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { confirmPayment, getMyOrder } from "../../../src/api/commerce";
import { useCart } from "../../../src/cart/CartProvider";
import { useT } from "../../../src/i18n";
import { FirstOrderAlerts } from "../../../src/notifications/FirstOrderAlerts";
import { parseConfirmQuery } from "../../../src/payment/redirect";
import { useSession } from "../../../src/session/SessionProvider";
import { shipByDate } from "../../../src/orders/status";

type Placed = { orderId: string; amountKrw: number; shipBy: Date | null };

/** Toss success redirect. The amount is re-checked server side against the order before approval (P3 exit). */
export default function CheckoutSuccessScreen() {
  const { t } = useT();
  const params = useLocalSearchParams();
  const { token } = useSession();
  const { reload } = useCart();
  const [failed, setFailed] = useState(false);
  const [placed, setPlaced] = useState<Placed | null>(null);

  useEffect(() => {
    const query = parseConfirmQuery(params as Record<string, string | string[] | undefined>);
    if (!query || !token) {
      setFailed(true);
      return;
    }
    confirmPayment(token, query)
      .then(async (res) => {
        await reload();
        if (res.status === "WAITING_FOR_DEPOSIT" && res.virtualAccount) {
          router.replace({
            pathname: "/(shop)/checkout/virtual-account",
            params: {
              orderId: res.orderId,
              amount: String(res.amountKrw),
              bankCode: res.virtualAccount.bankCode,
              accountNumber: res.virtualAccount.accountNumber,
              dueAt: res.virtualAccount.dueAt,
            },
          });
          return;
        }
        const order = await getMyOrder(token, res.orderId).catch(() => null);
        setPlaced({ orderId: res.orderId, amountKrw: res.amountKrw, shipBy: shipByDate(order?.paidAt) });
      })
      .catch(() => setFailed(true));
    // Runs once per redirect; params are stable for this screen instance.
  }, []);

  if (placed) {
    return (
      <Screen>
        <Icon name="check" size={56} color={color.success} />
        <Txt variant="title" accessibilityRole="header">{t("orderDone.title")}</Txt>
        <Txt variant="bodyLg">{t("orderDone.total", { amount: formatKrw(placed.amountKrw) })}</Txt>
        {placed.shipBy ? <Txt variant="caption" dim>{t("orderDone.shipBy", { date: placed.shipBy.toLocaleDateString(undefined, { weekday: "short", month: "short", day: "numeric" }) })}</Txt> : null}
        <Txt variant="caption" dim>{t("orderDone.receiptSent")}</Txt>
        <FirstOrderAlerts />
        <Button label={t("orderDone.viewOrder")} kind="glass" onPress={() => router.replace({ pathname: "/(shop)/orders/[id]", params: { id: placed.orderId } })} />
        <Button label={t("orderDone.keepShopping")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)")} />
      </Screen>
    );
  }
  if (!failed) return <Screen><Txt variant="bodyLg" accessibilityRole="progressbar">{t("order.confirming")}</Txt></Screen>;
  return (
    <Screen>
      <Txt variant="title" accessibilityRole="alert">{t("order.paymentFailed")}</Txt>
      <Button label={t("order.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
    </Screen>
  );
}
