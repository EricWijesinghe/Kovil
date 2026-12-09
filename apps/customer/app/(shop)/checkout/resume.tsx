import { Button, Glass, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { Platform } from "react-native";
import { resumeCheckout } from "../../../src/api/commerce";
import { listPaymentMethods } from "../../../src/api/paymentMethods";
import { ApiError } from "../../../src/api/client";
import type { ResumableCheckout } from "../../../src/api/commerceTypes";
import { recheckOutcome, type RecheckOutcome } from "../../../src/checkout/checkoutMath";
import { useT } from "../../../src/i18n";
import { checkoutErrorKey } from "../../../src/payment/checkoutError";
import { requestTossPayment } from "../../../src/payment/toss";
import { selectionFor } from "../../../src/payment/methods";
import { useSession } from "../../../src/session/SessionProvider";

type Check = { phase: "checking" } | { phase: "done"; outcome: RecheckOutcome; checkout?: ResumableCheckout };

/** Resume an unpaid order: the server re-checks stock, coupons and amount before payment reopens. */
export default function CheckoutResumeScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { orderId } = useLocalSearchParams<{ orderId: string }>();
  const [check, setCheck] = useState<Check>({ phase: "checking" });
  const [paying, setPaying] = useState(false);
  const [payError, setPayError] = useState<string | null>(null);

  useEffect(() => {
    if (!token || !orderId) return;
    setCheck({ phase: "checking" });
    resumeCheckout(token, orderId)
      .then((checkout) => setCheck({ phase: "done", outcome: "READY", checkout }))
      .catch((e: unknown) =>
        // A network failure has no problem code, so it must not read as READY.
        setCheck({ phase: "done", outcome: recheckOutcome(e instanceof ApiError ? e.code : "UNKNOWN") }),
      );
  }, [token, orderId]);

  // Reopens the same Toss payment with the server's params; the method is the last one the buyer used.
  const continuePayment = async () => {
    if (check.phase !== "done" || !check.checkout?.toss || !token) return;
    const toss = check.checkout.toss;
    setPaying(true);
    setPayError(null);
    try {
      const lastUsed = await listPaymentMethods(token).then((list) => list.lastUsed).catch(() => null);
      await requestTossPayment(toss, Platform.OS, selectionFor(lastUsed));
    } catch (e) {
      setPayError(t(checkoutErrorKey(e)));
    } finally {
      setPaying(false);
    }
  };

  return (
    <Screen calm>
      <Txt variant="title">{t("resume.screen.title")}</Txt>
      {check.phase === "checking" ? (
        <Txt variant="body" dim accessibilityRole="progressbar">{t("resume.checking")}</Txt>
      ) : check.outcome === "READY" && check.checkout ? (
        <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="summary">
          <Txt variant="bodyLg">{t("resume.ready.title")}</Txt>
          <Txt variant="body">{formatKrw(check.checkout.totalKrw)}</Txt>
          <Txt variant="caption" dim>
            {t("resume.ready.hold", { time: new Date(check.checkout.expiresAt).toLocaleTimeString() })}
          </Txt>
        </Glass>
      ) : (
        <Txt tone={color.danger} accessibilityRole="alert">{t(`resume.outcome.${check.outcome}`)}</Txt>
      )}
      {check.phase === "done" && check.outcome === "READY" && check.checkout?.toss ? (
        <>
          {payError ? <Txt tone={color.danger} accessibilityRole="alert">{payError}</Txt> : null}
          <Button
            label={paying ? t("order.paying") : t("resume.continue")}
            kind="pay"
            busy={paying}
            disabled={paying}
            onPress={() => void continuePayment()}
          />
        </>
      ) : null}
      {check.phase === "done" && check.outcome !== "READY" ? (
        <Button label={t("resume.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
      ) : null}
    </Screen>
  );
}
