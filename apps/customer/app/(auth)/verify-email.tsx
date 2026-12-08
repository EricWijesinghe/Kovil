import { Button, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { useT } from "../../src/i18n";
import { RESEND_SECONDS, formatCountdown } from "../../src/auth/resendTimer";

/** Email sent after signup. Resend unlocks when the countdown reaches zero. */
export default function VerifyEmailScreen() {
  const { t } = useT();
  const [left, setLeft] = useState(RESEND_SECONDS);
  useEffect(() => {
    if (left <= 0) return;
    const id = setTimeout(() => setLeft((s) => s - 1), 1000);
    return () => clearTimeout(id);
  }, [left]);
  return (
    <Screen>
      <Txt variant="headline" accessibilityRole="header">{t("signupFlow.verify.title")}</Txt>
      <Txt variant="title">{t("signupFlow.verify.heading")}</Txt>
      <Txt variant="body" dim>{t("signupFlow.verify.body")}</Txt>
      <Button
        label={left > 0 ? t("signupFlow.verify.resendIn", { time: formatCountdown(left) }) : t("signupFlow.verify.resend")}
        kind="glass"
        disabled={left > 0}
        onPress={() => setLeft(RESEND_SECONDS)}
      />
      <Button label={t("signupFlow.verify.done")} onPress={() => router.replace("/(shop)/style-quiz/style")} />
    </Screen>
  );
}
