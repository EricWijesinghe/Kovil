import { Button, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { ApiError } from "../api/client";
import { confirmPasswordReset } from "../api/auth";
import { useT } from "../i18n";
import { PasswordRules } from "./PasswordRules";
import { isPassword } from "./validate";

/** C-11: reached from the emailed link (?token). Sets the new password, then sends the user to log in. */
export function ResetPassword({ token }: { token: string | undefined }) {
  const { t } = useT();
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);

  const errorFor = (e: unknown) => t(e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC");

  const save = async () => {
    if (!token) return setError(t("auth.error.EMAIL_LINK_INVALID"));
    if (!isPassword(password)) return setError(t("auth.error.PASSWORD_TOO_SHORT"));
    setBusy(true);
    setError(undefined);
    try {
      await confirmPasswordReset(token, password);
      setDone(true);
    } catch (e) {
      setError(errorFor(e));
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
          {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
          <Button label={t("auth.reset.save")} onPress={save} busy={busy} />
        </>
      )}
    </GlassCard>
  );
}
