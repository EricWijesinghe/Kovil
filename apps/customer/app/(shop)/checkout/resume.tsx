import { Button, Glass, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { Platform } from "react-native";
import { resumeCheckout } from "../../../src/api/commerce";
import { ApiError } from "../../../src/api/client";
import { listPaymentMethods } from "../../../src/api/paymentMethods";
import type { ResumableCheckout } from "../../../src/api/commerceTypes";
import { KoreanCardGuide } from "../../../src/checkout/KoreanCardGuide";
import { recheckOutcome, type RecheckOutcome } from "../../../src/checkout/checkoutMath";
import { checkoutErrorKey } from "../../../src/payment/checkoutError";
import { resumeSelection } from "../../../src/payment/methods";
import { requestTossPayment } from "../../../src/payment/toss";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type Check = { phase: "checking" } | { phase: "done"; outcome: RecheckOutcome; checkout?: ResumableCheckout };

/** Resume an unpaid order: the server re-checks stock, coupons and amount before payment reopens. */
export default function CheckoutResumeScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { orderId } = useLocalSearchParams<{ orderId: string }>();
  const [check, setCheck] = useState<Check>({ phase: "checking" });
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [guided, setGuided] = useState<ResumableCheckout["toss"] | null>(null);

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

  // Reopens payment with the same method the buyer last chose; Korean cards show the English guide first.
  const payAgain = async (toss: NonNullable<ResumableCheckout["toss"]>) => {
    if (!token) return;
    setBusy(true);
    setError(null);
    try {
      const list = await listPaymentMethods(token);
      if (list.lastUsed === "KOREAN_CARD") {
        setGuided(toss);
        return;
      }
      await requestTossPayment(toss, Platform.OS, resumeSelection(list.lastUsed));
    } catch (e) {
      setError(t(checkoutErrorKey(e)));
    } finally {
      setBusy(false);
    }
  };

  const payGuided = async (toss: NonNullable<ResumableCheckout["toss"]>) => {
    setBusy(true);
    try {
      await requestTossPayment(toss, Platform.OS, resumeSelection("KOREAN_CARD"));
    } catch (e) {
      setError(t(checkoutErrorKey(e)));
    } finally {
      setBusy(false);
    }
  };

  if (guided) {
    return (
      <Screen calm>
        <KoreanCardGuide busy={busy} onContinue={() => void payGuided(guided)} onBack={() => setGuided(null)} />
        {error ? <Txt tone={color.danger} accessibilityRole="alert">{error}</Txt> : null}
      </Screen>
    );
  }

  const toss = check.phase === "done" ? check.checkout?.toss : undefined;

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
      {error ? <Txt tone={color.danger} accessibilityRole="alert">{error}</Txt> : null}
      {toss ? (
        <Button label={t("resume.pay")} kind="pay" busy={busy} disabled={busy} onPress={() => void payAgain(toss)} />
      ) : null}
      {check.phase === "done" && check.outcome !== "READY" ? (
        <Button label={t("resume.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
      ) : null}
    </Screen>
  );
}
