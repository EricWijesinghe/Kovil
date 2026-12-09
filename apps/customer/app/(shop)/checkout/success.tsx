import { Button, Icon, Screen, Txt, color, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { confirmPayment } from "../../../src/api/commerce";
import { useCart } from "../../../src/cart/CartProvider";
import { useT } from "../../../src/i18n";
import { needsOrderAlertsPrompt } from "../../../src/notifications/orderAlerts";
import { OrderAlertsCard } from "../../../src/notifications/OrderAlertsCard";
import { parseConfirmQuery } from "../../../src/payment/redirect";
import { useSession } from "../../../src/session/SessionProvider";

type Placed = { orderId: string; amountKrw: number };

/** Toss success redirect. The amount is re-checked server side against the order before approval (P3 exit). */
export default function CheckoutSuccessScreen() {
  const { t } = useT();
  const params = useLocalSearchParams();
  const { token } = useSession();
  const { reload } = useCart();
  const [failed, setFailed] = useState(false);
  const [placed, setPlaced] = useState<Placed | null>(null);
  const [askAlerts, setAskAlerts] = useState(false);

  // Alerts are asked only right after the first order (C-15); a failed lookup just skips the card.
  useEffect(() => {
    if (!placed || !token) return;
    needsOrderAlertsPrompt(token).then(setAskAlerts, () => setAskAlerts(false));
  }, [placed, token]);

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
        setPlaced({ orderId: res.orderId, amountKrw: res.amountKrw });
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
        <Txt variant="caption" dim>{t("orderDone.receiptSent")}</Txt>
        {askAlerts ? <OrderAlertsCard onDone={() => setAskAlerts(false)} /> : null}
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
