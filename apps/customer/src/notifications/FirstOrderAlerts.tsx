import { Button, GlassCard, Icon, Txt, color } from "@kovil/ui";
import * as Notifications from "expo-notifications";
import { useEffect, useState } from "react";
import { listMyOrders } from "../api/commerce";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { registerPushDevice } from "./pushRegistration";

type Phase = "checking" | "show" | "hidden";

/**
 * Right after the first order (C-15): explains why alerts help, and only then asks the system for
 * permission. Shows once, when the buyer has a single order and has not granted notifications yet.
 */
export function FirstOrderAlerts() {
  const { t } = useT();
  const { token, me } = useSession();
  const [phase, setPhase] = useState<Phase>("checking");

  useEffect(() => {
    if (!token) return undefined;
    let live = true;
    Promise.all([listMyOrders(token), Notifications.getPermissionsAsync()])
      .then(([page, permission]) => {
        if (live) setPhase(page.items.length <= 1 && !permission.granted ? "show" : "hidden");
      })
      .catch(() => {
        if (live) setPhase("hidden");
      });
    return () => {
      live = false;
    };
  }, [token]);

  if (phase !== "show" || !token) return null;
  const turnOn = () => {
    setPhase("hidden");
    registerPushDevice(token, me?.locale ?? "en", { prompt: true }).catch((e: unknown) => console.warn("push registration failed", e));
  };
  return (
    <GlassCard>
      <Icon name="bell" size={22} color={color.text} />
      <Txt variant="bodyLg">{t("orderDone.alertsTitle")}</Txt>
      <Txt variant="caption" dim>{t("orderDone.alertsBody")}</Txt>
      <Button label={t("orderDone.alertsOn")} onPress={turnOn} />
      <Button label={t("orderDone.alertsLater")} kind="glass" onPress={() => setPhase("hidden")} />
    </GlassCard>
  );
}
