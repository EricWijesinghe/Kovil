import { Button, GlassCard, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { ApiError } from "../api/client";
import { useT } from "../i18n";
import { RESEND_SECONDS, formatCountdown } from "./resendTimer";

/** C-09: "check your inbox". Resend unlocks after the cooldown; a failed resend says so. */
export function EmailInbox({ email, onResend, onChangeEmail }: {
  email: string; onResend: () => Promise<void>; onChangeEmail: () => void;
}) {
  const { t } = useT();
  const [remaining, setRemaining] = useState(RESEND_SECONDS);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);

  useEffect(() => {
    if (remaining <= 0) return;
    const id = setTimeout(() => setRemaining((r) => r - 1), 1000);
    return () => clearTimeout(id);
  }, [remaining]);

  const resend = async () => {
    setBusy(true);
    setError(undefined);
    try {
      await onResend();
      setRemaining(RESEND_SECONDS);
    } catch (e) {
      setError(t(e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard strong style={{ padding: space.xl, gap: space.md }}>
      <Txt variant="title">{t("auth.inbox.title")}</Txt>
      <Txt dim>{t("auth.inbox.body", { email })}</Txt>
      <Txt variant="caption" dim>{t("auth.inbox.didntGet")}</Txt>
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
      <Button label={remaining > 0 ? t("auth.inbox.resendIn", { time: formatCountdown(remaining) }) : t("auth.inbox.resend")} onPress={resend} busy={busy} disabled={remaining > 0 || busy} kind="glass" />
      <Button label={t("auth.inbox.changeEmail")} onPress={onChangeEmail} kind="glass" />
    </GlassCard>
  );
}
