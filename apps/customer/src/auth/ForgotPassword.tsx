import { Button, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { ApiError } from "../api/client";
import { requestPasswordReset } from "../api/auth";
import { useT } from "../i18n";
import { isEmail } from "./validate";

/** C-11: send a reset link; the same screen flips to a sent state. */
export function ForgotPassword({ initialEmail, onBack }: { initialEmail: string; onBack: () => void }) {
  const { t } = useT();
  const [email, setEmail] = useState(initialEmail);
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);

  const send = async () => {
    if (!isEmail(email)) return setError(t("auth.error.EMAIL_INVALID"));
    setBusy(true);
    setError(undefined);
    try {
      await requestPasswordReset(email.trim());
      setSent(true);
    } catch (e) {
      setError(t(e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard strong style={{ padding: space.xl, gap: space.md }}>
      <Txt variant="title">{t("auth.forgot.title")}</Txt>
      {sent ? (
        <Txt tone={color.success}>{t("auth.forgot.sent")}</Txt>
      ) : (
        <>
          <Txt dim>{t("auth.forgot.body")}</Txt>
          <Field label={t("auth.email")} value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" autoComplete="email" />
          {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
          <Button label={t("auth.forgot.send")} onPress={send} busy={busy} />
        </>
      )}
      <Button kind="glass" label={t("auth.forgot.back")} onPress={onBack} />
    </GlassCard>
  );
}
