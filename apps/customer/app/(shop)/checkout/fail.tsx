import { Button, Glass, Screen, Txt, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useT } from "../../../src/i18n";
import { failReasonKey } from "../../../src/payment/failReason";

/** Toss fail redirect (GET /v1/payments/fail is the server leg). Shows a translated reason and the next steps; raw PG text is never rendered (C-43). */
export default function CheckoutFailScreen() {
  const { t } = useT();
  const { code } = useLocalSearchParams<{ code?: string }>();
  return (
    <Screen>
      <Txt variant="title" accessibilityRole="alert">{t("payment.fail.title")}</Txt>
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="summary">
        <Txt variant="bodyLg">{t(failReasonKey(code))}</Txt>
        <Txt variant="caption" dim>{t("payment.fail.others")}</Txt>
        <Txt variant="caption" dim>{t("payment.fail.othersList")}</Txt>
      </Glass>
      <Txt variant="caption" faint>{t("order.paymentFailedHint")}</Txt>
      <Button label={t("payment.fail.tryAnother")} kind="primary" onPress={() => router.replace("/(shop)/checkout")} />
      <Button
        label={t("payment.fail.useKorean")}
        kind="glass"
        onPress={() => router.replace({ pathname: "/(shop)/checkout", params: { method: "KOREAN_CARD" } })}
      />
      <Button label={t("order.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
    </Screen>
  );
}
