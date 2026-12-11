import { Button, Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useT } from "../../../src/i18n";
import { failReasonKey } from "../../../src/payment/failReason";

/** Toss fail redirect (GET /v1/payments/fail is the server leg). Shows a translated reason, never raw Toss text. */
export default function CheckoutFailScreen() {
  const { t } = useT();
  const { code } = useLocalSearchParams<{ code?: string }>();
  return (
    <Screen>
      <Txt variant="title" accessibilityRole="alert">{t("order.paymentFailed")}</Txt>
      <Txt variant="body">{t(failReasonKey(code))}</Txt>
      <Txt variant="caption" faint>{t("order.paymentFailedHint")}</Txt>
      <Button
        label={t("order.tryAnotherCard")}
        kind="primary"
        onPress={() => router.replace({ pathname: "/(shop)/checkout", params: { method: "OVERSEAS_CARD" } })}
      />
      <Button
        label={t("order.useKoreanCardOrBank")}
        kind="glass"
        onPress={() => router.replace({ pathname: "/(shop)/checkout", params: { method: "KOREAN_CARD" } })}
      />
      <Button label={t("order.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
    </Screen>
  );
}
