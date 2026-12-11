import { Button, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../../../src/i18n";

/** Failure reasons the customer can recognise; shown as a checklist, never the raw PG text. */
const FAIL_REASONS = ["verificationCode", "cardLimit", "canceled", "other"] as const;

/** Toss fail redirect (GET /v1/payments/fail is the server leg). Shows a fixed message; raw Toss text is never rendered. */
export default function CheckoutFailScreen() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title" accessibilityRole="alert">{t("order.paymentFailed")}</Txt>
      <Txt variant="caption" faint>{t("order.paymentFailedHint")}</Txt>
      <Txt variant="bodyLg">{t("order.failReason.title")}</Txt>
      {FAIL_REASONS.map((r) => (
        <Txt key={r} variant="body">{`• ${t(`order.failReason.${r}`)}`}</Txt>
      ))}
      <Button label={t("order.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
    </Screen>
  );
}
