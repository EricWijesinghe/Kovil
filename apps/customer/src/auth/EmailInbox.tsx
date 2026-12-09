import { Button, GlassCard, Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { useT } from "../i18n";

/** Resend cooldown in seconds (C-09). */
export const RESEND_COOLDOWN_SECONDS = 60;

/** C-09: "check your inbox". Resend unlocks after 60 seconds; "I verified it" continues the sign-up. */
export function EmailInbox({ email, onResend, onChangeEmail, onVerified }: {
  email: string; onResend: () => Promise<void>; onChangeEmail: () => void; onVerified: () => void;
}) {
  const { t } = useT();
  const [remaining, setRemaining] = useState(RESEND_COOLDOWN_SECONDS);

  useEffect(() => {
    if (remaining <= 0) return;
    const id = setTimeout(() => setRemaining((r) => r - 1), 1000);
    return () => clearTimeout(id);
  }, [remaining]);

  const resend = async () => {
    await onResend();
    setRemaining(RESEND_COOLDOWN_SECONDS);
  };

  return (
    <GlassCard strong style={{ padding: space.xl, gap: space.md }}>
      <Txt variant="title">{t("auth.inbox.title")}</Txt>
      <Txt dim>{t("auth.inbox.body", { email })}</Txt>
      <Button label={t("auth.inbox.verified")} onPress={onVerified} />
      <Button label={remaining > 0 ? t("auth.inbox.resendIn", { seconds: remaining }) : t("auth.inbox.resend")} onPress={resend} disabled={remaining > 0} kind="glass" />
      <Button label={t("auth.inbox.changeEmail")} onPress={onChangeEmail} kind="glass" />
    </GlassCard>
  );
}
