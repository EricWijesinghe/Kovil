import { useEffect } from "react";
import * as Notifications from "expo-notifications";
import { Platform } from "react-native";
import { apiRequest } from "../api/client";
import { useSession } from "../session/SessionProvider";
import { disableWebPush, enableWebPush } from "./webPush";

/** EAS project id from build env; getExpoPushTokenAsync needs it outside Expo Go. */
const PROJECT_ID = process.env.EXPO_PUBLIC_EAS_PROJECT_ID;

/**
 * Fetches this install's Expo push token and registers it for the signed-in user.
 * `prompt` shows the OS permission dialog; without it, registers only when already granted.
 * Returns the server id (keep it for unregister on logout), or undefined when not granted.
 */
export async function registerPushDevice(
  accessToken: string,
  locale: string,
  { prompt }: { prompt: boolean },
): Promise<number | undefined> {
  if (!PROJECT_ID) throw new Error("EXPO_PUBLIC_EAS_PROJECT_ID is not set");
  const current = await Notifications.getPermissionsAsync();
  const granted = current.granted || (prompt && (await Notifications.requestPermissionsAsync()).granted);
  if (!granted) return undefined;
  const { data: token } = await Notifications.getExpoPushTokenAsync({ projectId: PROJECT_ID });
  const platform = Platform.OS === "ios" ? "IOS" : "ANDROID";
  const res = await apiRequest<{ id: number }>("/v1/me/push-tokens", {
    method: "POST",
    token: accessToken,
    body: { token, platform, locale },
  });
  return res.id;
}

/** Call on logout, before the access token is dropped. Server side is idempotent. */
export async function unregisterPushDevice(accessToken: string, id: number): Promise<void> {
  await apiRequest<void>(`/v1/me/push-tokens/${id}`, { method: "DELETE", token: accessToken });
}

/** Registers this device while signed in; unregisters when the token goes away (sign-out). */
export function usePushRegistration(): void {
  const { token, me } = useSession();
  const locale = me?.locale;
  useEffect(() => {
    if (!token || !locale) return undefined;
    let id: number | undefined;
    const web = Platform.OS === "web";
    // No OS prompt at app start: the permission ask happens after the first order (checkout success).
    // On web only the installed app with an existing grant re-registers; a plain tab stays on email.
    (web ? enableWebPush(token, locale, { prompt: false }) : registerPushDevice(token, locale, { prompt: false })).then(
      (value) => {
        id = value;
      },
      (e: unknown) => console.warn("push registration failed", e),
    );
    return () => {
      if (id === undefined) return;
      (web ? disableWebPush(token, id) : unregisterPushDevice(token, id)).catch((e: unknown) => console.warn("push unregister failed", e));
    };
  }, [token, locale]);
}
