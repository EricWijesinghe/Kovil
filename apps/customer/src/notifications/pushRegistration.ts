import { useEffect } from "react";
import * as Notifications from "expo-notifications";
import { Platform } from "react-native";
import { apiRequest } from "../api/client";
import { useSession } from "../session/SessionProvider";

/** EAS project id from build env; getExpoPushTokenAsync needs it outside Expo Go. */
const PROJECT_ID = process.env.EXPO_PUBLIC_EAS_PROJECT_ID;

/** Last device registration this session, so sign-out can unregister it whichever screen registered it. */
let lastRegistration: { token: string; id: number } | undefined;

/**
 * Fetches this install's Expo push token and registers it for the signed-in user.
 * prompt=false only registers when permission is already granted (sign-in never shows the system dialog).
 * prompt=true is used by the order-alert screen after its in-app reason. Returns the server id, or undefined when not granted.
 */
export async function registerPushDevice(
  accessToken: string,
  locale: string,
  prompt: boolean,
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
  lastRegistration = { token: accessToken, id: res.id };
  return res.id;
}

/** Call on logout, before the access token is dropped. Server side is idempotent. */
export async function unregisterPushDevice(accessToken: string, id: number): Promise<void> {
  await apiRequest<void>(`/v1/me/push-tokens/${id}`, { method: "DELETE", token: accessToken });
}

/** Registers this device while already permitted; unregisters on sign-out. Never prompts (C-15). */
export function usePushRegistration(): void {
  const { token, me } = useSession();
  const locale = me?.locale;
  useEffect(() => {
    if (!token || !locale) return undefined;
    registerPushDevice(token, locale, false).catch((e: unknown) => console.warn("push registration failed", e));
    return () => {
      const reg = lastRegistration;
      if (!reg || reg.token !== token) return;
      lastRegistration = undefined;
      unregisterPushDevice(token, reg.id).catch((e: unknown) => console.warn("push unregister failed", e));
    };
  }, [token, locale]);
}
