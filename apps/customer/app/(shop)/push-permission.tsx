import { Button, Icon, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { registerPushDevice } from "../../src/notifications/pushRegistration";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

type Phase = "ask" | "busy" | "denied";

/** In-app reason shown before the system notification dialog (C-15). Allow prompts; Not now leaves it undecided. */
export default function PushPermissionScreen() {
  const { t } = useT();
  const { token, me } = useSession();
  const [phase, setPhase] = useState<Phase>("ask");

  const allow = () => {
    if (!token || !me) {
      router.back();
      return;
    }
    setPhase("busy");
    registerPushDevice(token, me.locale, true).then(
      (id) => (id === undefined ? setPhase("denied") : router.back()),
      (e: unknown) => {
        console.warn("push permission failed", e);
        setPhase("denied");
      },
    );
  };

  return (
    <Screen>
      <Icon name="bell" size={56} color={color.brand.bg} />
      <Txt variant="title" accessibilityRole="header">{t("push.permission.title")}</Txt>
      <Txt variant="body" dim>{t("push.permission.body")}</Txt>
      {phase === "denied" ? <Txt variant="caption" accessibilityRole="alert">{t("push.permission.denied")}</Txt> : null}
      <Button label={t("push.permission.allow")} onPress={allow} disabled={phase === "busy"} busy={phase === "busy"} />
      <Button label={t("push.permission.later")} kind="glass" onPress={() => router.back()} />
    </Screen>
  );
}
