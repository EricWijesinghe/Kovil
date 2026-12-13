import { Button, GlassCard, Txt } from "@kovil/ui";
import { useT } from "../i18n";
import { useLoginGate } from "./LoginGate";

/** Guest-only sign-up offer (C-03): replaces the member survey band on home and My page. */
export function GuestSignupBand() {
  const { t } = useT();
  const { openLoginSheet } = useLoginGate();
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("guest.signup.title")}</Txt>
      <Button label={t("guest.signup.button")} onPress={() => openLoginSheet()} />
    </GlassCard>
  );
}
