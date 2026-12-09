import { Button, Screen, Txt, color } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { ApiError } from "../../src/api/client";
import { verifyEmail } from "../../src/api/auth";
import { useT } from "../../src/i18n";

/** Deep link target from the verification mail (C-09): kovil://verify-email?token=... */
export default function VerifyEmailScreen() {
  const { t } = useT();
  const { token } = useLocalSearchParams<{ token?: string }>();
  const [state, setState] = useState<"busy" | "done" | string>("busy");

  useEffect(() => {
    const value = typeof token === "string" ? token : "";
    verifyEmail(value)
      .then(() => setState("done"))
      .catch((e: unknown) => setState(e instanceof ApiError ? e.code : "GENERIC"));
  }, [token]);

  if (state === "busy") return null;
  if (state === "done") {
    return (
      <Screen>
        <Txt variant="title">{t("auth.verified.title")}</Txt>
        <Txt dim>{t("auth.verified.body")}</Txt>
        <Button label={t("auth.verified.login")} onPress={() => router.replace("/(auth)/sign-in")} />
      </Screen>
    );
  }
  return (
    <Screen>
      <Txt variant="title" tone={color.danger}>{t(`auth.error.${state}`)}</Txt>
      <Button label={t("auth.signIn")} onPress={() => router.replace("/(auth)/sign-in")} />
    </Screen>
  );
}
