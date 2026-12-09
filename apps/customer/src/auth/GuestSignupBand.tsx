import { Button, GlassCard, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../i18n";

/** Guest-only sign-up offer (C-03): replaces the member survey band on home and My page. */
export function GuestSignupBand() {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("guest.signup.title")}</Txt>
      <Txt variant="caption" dim>{t("guest.signup.body")}</Txt>
      <Button label={t("guest.signup.button")} onPress={() => router.push("/(auth)/sign-in")} />
    </GlassCard>
  );
}
