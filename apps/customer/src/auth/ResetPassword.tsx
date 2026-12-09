import { Button, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { ApiError } from "../api/client";
import { confirmPasswordReset } from "../api/auth";
import { useT } from "../i18n";
import { PasswordRules } from "./PasswordRules";
import { isPassword } from "./validate";

/** C-11 landing from the reset mail. Sets the new password, then sends the user to log in. */
export function ResetPassword({ token }: { token: string }) {
  const { t } = useT();
  const [password, setPassword] = useState("");
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);

  const save = async () => {
    if (!isPassword(password)) return setError("PASSWORD_TOO_SHORT");
    setBusy(true);
    setError(undefined);
    try {
      await confirmPasswordReset(token, password);
      setDone(true);
    } catch (e) {
      setError(e instanceof ApiError ? e.code : "GENERIC");
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard strong style={{ padding: space.xl, gap: space.md }}>
      <Txt variant="title">{t("auth.reset.title")}</Txt>
      {done ? (
        <>
          <Txt tone={color.success}>{t("auth.reset.done")}</Txt>
          <Button label={t("auth.reset.login")} onPress={() => router.replace("/(auth)/sign-in")} />
        </>
      ) : (
        <>
          <Txt dim>{t("auth.reset.body")}</Txt>
          <Field label={t("auth.password")} value={password} onChangeText={setPassword} secureTextEntry autoComplete="new-password" />
          <PasswordRules password={password} />
          {error ? <Txt variant="caption" tone={color.danger}>{t(`auth.error.${error}`)}</Txt> : null}
          <Button label={t("auth.reset.save")} onPress={save} busy={busy} />
        </>
      )}
    </GlassCard>
  );
}
