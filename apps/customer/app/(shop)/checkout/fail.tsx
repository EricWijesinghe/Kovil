import { Button, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../../../src/i18n";

/** Toss fail redirect (GET /v1/payments/fail is the server leg). Shows a fixed message; raw Toss text is never rendered. */
export default function CheckoutFailScreen() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title" accessibilityRole="alert">{t("order.paymentFailed")}</Txt>
      <Txt variant="caption" faint>{t("order.paymentFailedHint")}</Txt>
      <Button label={t("order.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
    </Screen>
  );
}
