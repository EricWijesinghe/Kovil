import { Button, Icon, Screen, Txt, color, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { confirmPayment, getMyOrder } from "../../../src/api/commerce";
import { addBusinessDays, DISPATCH_BUSINESS_DAYS } from "../../../src/orders/status";
import { registerPushDevice } from "../../../src/notifications/pushRegistration";
import { useOrderAlertOffer } from "../../../src/notifications/useOrderAlertOffer";
import { useCart } from "../../../src/cart/CartProvider";
import { useT } from "../../../src/i18n";
import { parseConfirmQuery } from "../../../src/payment/redirect";
import { pollUntilSettled } from "../../../src/payment/settle";
import { useSession } from "../../../src/session/SessionProvider";

type Placed = { orderId: string; amountKrw: number; shipBy: Date };

/** Toss success redirect. The amount is re-checked server side against the order before approval (P3 exit). */
export default function CheckoutSuccessScreen() {
  const { t, locale } = useT();
  const params = useLocalSearchParams();
  const { token } = useSession();
  const { reload } = useCart();
  const [failed, setFailed] = useState(false);
  const [placed, setPlaced] = useState<Placed | null>(null);
  const [pushAsked, setPushAsked] = useState(false);
  // C-15: the alert card (then the OS prompt) shows only after the member's first order.
  const offerAlerts = useOrderAlertOffer(token, placed?.orderId ?? null);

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
        // The order can still read pending right after Toss approval; wait it out instead of showing a waiting state.
        await pollUntilSettled(() => getMyOrder(token, res.orderId).then((o) => o.status)).catch(() => "UNKNOWN");
        setPlaced({ orderId: res.orderId, amountKrw: res.amountKrw, shipBy: addBusinessDays(new Date(), DISPATCH_BUSINESS_DAYS) });
      })
      .catch(() => setFailed(true));
    // Runs once per redirect; params are stable for this screen instance.
  }, []);

  if (placed) {
    const shipBy = placed.shipBy.toLocaleDateString(locale, { month: "short", day: "numeric", timeZone: "UTC" });
    // Permission is asked here, after the first order, not at app start.
    const allowPush = () => {
      if (!token) return;
      registerPushDevice(token, locale, { prompt: true })
        .catch((e: unknown) => console.warn("push registration failed", e))
        .finally(() => setPushAsked(true));
    };
    return (
      <Screen>
        <Icon name="check" size={56} color={color.success} />
        <Txt variant="title" accessibilityRole="header">{t("orderDone.title")}</Txt>
        <Txt variant="bodyLg">{t("orderDone.total", { amount: formatKrw(placed.amountKrw) })}</Txt>
        <Txt variant="bodyLg">{t("orderDone.shipBy", { date: shipBy })}</Txt>
        <Txt variant="caption" dim>{t("orderDone.receiptSent")}</Txt>
        {pushAsked || !offerAlerts ? null : (
          <>
            <Txt variant="headline">{t("orderDone.pushTitle")}</Txt>
            <Txt variant="caption" dim>{t("orderDone.pushBody")}</Txt>
            <Button label={t("orderDone.pushAllow")} onPress={allowPush} />
            <Button label={t("orderDone.pushLater")} kind="glass" onPress={() => setPushAsked(true)} />
          </>
        )}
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
