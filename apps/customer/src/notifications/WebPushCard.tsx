import { useCallback, useEffect, useState } from "react";
import { Platform, View } from "react-native";
import { Button, Txt, color } from "@kovil/ui";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { enableWebPush, readWebPushState, type WebPushState } from "./webPush";

/**
 * Web only: alerts on this device. The installed app can turn on web push; a browser tab is told
 * alerts arrive by email instead (c-notif-settings note).
 */
export function WebPushCard() {
  const { t } = useT();
  const { token, me } = useSession();
  const [state, setState] = useState<WebPushState | undefined>(undefined);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (Platform.OS !== "web") return;
    readWebPushState().then(setState, () => setState("unsupported"));
  }, []);

  const turnOn = useCallback(async () => {
    if (!token) return;
    setBusy(true);
    setFailed(false);
    try {
      const id = await enableWebPush(token, me?.locale ?? "en", { prompt: true });
      setFailed(id === undefined);
      setState(await readWebPushState());
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  }, [token, me?.locale]);

  if (Platform.OS !== "web" || state === undefined) return null;
  if (state === "browser" || state === "unsupported") {
    return <Txt variant="caption" dim>{t("webPush.emailNote")}</Txt>;
  }
  return (
    <View style={{ gap: 8, paddingVertical: 8, borderTopWidth: 1, borderColor: color.line }}>
      <Txt variant="bodyLg">{t("webPush.title")}</Txt>
      <Txt variant="caption" dim>{t(`webPush.state.${state}`)}</Txt>
      {state === "off" ? <Button label={t("webPush.turnOn")} disabled={busy} onPress={turnOn} /> : null}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("webPush.failed")}</Txt> : null}
    </View>
  );
}
