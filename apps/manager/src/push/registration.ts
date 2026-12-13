import * as Notifications from "expo-notifications";
import { Platform } from "react-native";
import { EAS_PROJECT_ID } from "../config/env";
import { staffApi } from "../services";

/** Push needs the Manager's own EAS project (set by `eas init` under the company account). */
export const pushAvailable = (): boolean => EAS_PROJECT_ID !== "" && Platform.OS !== "web";

/**
 * Registers this install's Expo push token for the signed-in staff user (POST /v1/me/push-tokens, the same registry the
 * customer app uses). `prompt` shows the OS dialog. Returns the server id for unregistering, or undefined when not granted.
 */
export async function registerPush(locale: string, prompt: boolean): Promise<number | undefined> {
  if (!pushAvailable()) return undefined;
  const current = await Notifications.getPermissionsAsync();
  const granted = current.granted || (prompt && (await Notifications.requestPermissionsAsync()).granted);
  if (!granted) return undefined;
  const { data: token } = await Notifications.getExpoPushTokenAsync({ projectId: EAS_PROJECT_ID });
  const res = await staffApi.registerPushToken(token, Platform.OS === "ios" ? "IOS" : "ANDROID", locale);
  return res.id;
}

export const unregisterPush = (id: number): Promise<void> => staffApi.revokePushToken(id);

/** App icon badge mirrors open urgent work; failures (no permission) are harmless. */
export const setUrgentBadge = (n: number): Promise<boolean> =>
  Notifications.setBadgeCountAsync(n).catch(() => false);
