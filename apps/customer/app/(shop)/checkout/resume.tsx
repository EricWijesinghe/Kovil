import { Button, Glass, Screen, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { Platform } from "react-native";
import { resumeCheckout } from "../../../src/api/commerce";
import { ApiError } from "../../../src/api/client";
import { listPaymentMethods } from "../../../src/api/paymentMethods";
import type { ResumableCheckout, TossClientParams } from "../../../src/api/commerceTypes";
import { KoreanPayGuide } from "../../../src/checkout/KoreanPayGuide";
import { needsKrGuide } from "../../../src/checkout/krGuide";
import { checkoutErrorKey } from "../../../src/payment/checkoutError";
import { mvpPreselect, toSelection, type PayMethodCode } from "../../../src/payment/methods";
import { withPgOverlay } from "../../../src/payment/pgOverlay";
import { pgOverlayFor } from "../../../src/payment/pgOverlaySpec";
import { requestTossPayment } from "../../../src/payment/toss";
import { recheckOutcome, type RecheckOutcome } from "../../../src/checkout/checkoutMath";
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
  const [guide, setGuide] = useState<{ toss: TossClientParams; code: PayMethodCode } | null>(null);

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

  // Relaunches the PG for the re-checked order with the method the buyer last chose (c-checkout-resume, C-44).
  const openPg = async (toss: TossClientParams, code: PayMethodCode) => {
    const run = () => requestTossPayment(toss, Platform.OS, toSelection(code));
    const overlay = pgOverlayFor(code, formatKrw(toss.amount), t);
    await (overlay ? withPgOverlay(overlay, run) : run());
  };

  const guarded = async (work: () => Promise<void>) => {
    setBusy(true);
    setError(null);
    try {
      await work();
    } catch (e) {
      setError(t(checkoutErrorKey(e)));
    } finally {
      setBusy(false);
    }
  };

  const continuePayment = (toss: TossClientParams) =>
    guarded(async () => {
      if (!token) return;
      const list = await listPaymentMethods(token);
      const code = mvpPreselect(list.methods, list.lastUsed) ?? "OVERSEAS_CARD";
      if (needsKrGuide(code)) {
        setGuide({ toss, code });
        return;
      }
      await openPg(toss, code);
    });

  if (guide) {
    return (
      <Screen>
        <KoreanPayGuide busy={busy} onContinue={() => void guarded(() => openPg(guide.toss, guide.code))} />
        {error ? <Txt tone={color.danger} accessibilityRole="alert">{error}</Txt> : null}
      </Screen>
    );
  }

  const toss = check.phase === "done" ? check.checkout?.toss : undefined;

  return (
    <Screen>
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
        <Button label={t("resume.pay")} kind="pay" busy={busy} disabled={busy} onPress={() => void continuePayment(toss)} />
      ) : null}
      {check.phase === "done" && check.outcome !== "READY" ? (
        <Button label={t("resume.backToCart")} kind="glass" onPress={() => router.replace("/(shop)/(tabs)/cart")} />
      ) : null}
    </Screen>
  );
}
