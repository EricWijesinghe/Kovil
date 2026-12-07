import { Button, Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { confirmPayment } from "../../../src/api/commerce";
import { useCart } from "../../../src/cart/CartProvider";
import { useT } from "../../../src/i18n";
import { parseConfirmQuery } from "../../../src/payment/redirect";
import { useSession } from "../../../src/session/SessionProvider";

/** Toss success redirect. The amount is re-checked server side against the order before approval (P3 exit). */
export default function CheckoutSuccessScreen() {
  const { t } = useT();
  const params = useLocalSearchParams();
  const { token } = useSession();
  const { reload } = useCart();
  const [failed, setFailed] = useState(false);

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
        router.replace({ pathname: "/(shop)/orders/[id]", params: { id: res.orderId } });
      })
      .catch(() => setFailed(true));
    // Runs once per redirect; params are stable for this screen instance.
  }, []);

  if (!failed) return <Screen><Txt variant="bodyLg" accessibilityRole="progressbar">{t("order.confirming")}</Txt></Screen>;
  return (
    <Screen>
      <Txt variant="title" accessibilityRole="alert">{t("order.paymentFailed")}</Txt>
      <Button label={t("order.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
    </Screen>
  );
}
