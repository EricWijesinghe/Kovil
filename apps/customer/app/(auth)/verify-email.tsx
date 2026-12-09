import { Button, Screen, Txt, color } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { ApiError } from "../../src/api/client";
import { confirmEmailVerification, resendVerificationEmail } from "../../src/api/auth";
import { EmailInbox } from "../../src/auth/EmailInbox";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

type Stage = "inbox" | "confirming" | "confirmed";

/**
 * C-09: after sign-up the user sees the inbox. Only the emailed link (opened with ?token) marks the
 * address verified; there is no button that skips the check.
 */
export default function VerifyEmailScreen() {
  const { t } = useT();
  const { token: linkToken, email = "", returnTo } = useLocalSearchParams<{ token?: string; email?: string; returnTo?: string }>();
  const { token } = useSession();
  const [stage, setStage] = useState<Stage>(linkToken ? "confirming" : "inbox");
  const [error, setError] = useState<string | undefined>(undefined);

  useEffect(() => {
    if (!linkToken) return;
    confirmEmailVerification(linkToken)
      .then(() => setStage("confirmed"))
      .catch((e) => {
        setError(t(e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC"));
        setStage("inbox");
      });
  }, [linkToken, t]);

  return (
    <Screen>
      <Txt variant="headline" accessibilityRole="header">{t("signupFlow.verify.title")}</Txt>
      {stage === "confirming" ? <Txt dim>{t("signupFlow.verify.confirming")}</Txt> : null}
      {stage === "confirmed" ? (
        <>
          <Txt tone={color.success}>{t("signupFlow.verify.confirmed")}</Txt>
          <Button label={t("signupFlow.verify.continue")} onPress={() => router.replace({ pathname: "/(auth)/terms", params: { returnTo: returnTo ?? "" } } as never)} />
        </>
      ) : null}
      {stage === "inbox" ? (
        <>
          {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
          <EmailInbox
            email={email}
            onResend={() => resendVerificationEmail(token)}
            onChangeEmail={() => router.replace("/(auth)/sign-up")}
          />
        </>
      ) : null}
    </Screen>
  );
}
