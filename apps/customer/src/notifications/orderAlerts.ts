import * as Notifications from "expo-notifications";
import { listMyOrders } from "../api/commerce";
import { isFirstOrder } from "./firstOrder";
import { registerPushDevice } from "./pushRegistration";

/** Asks for the alerts prompt only right after the first order, and only while alerts are not allowed. */
export async function needsOrderAlertsPrompt(token: string): Promise<boolean> {
  const [page, permission] = await Promise.all([listMyOrders(token), Notifications.getPermissionsAsync()]);
  return isFirstOrder(page) && !permission.granted;
}

/** Runs after the in-app reason card is tapped: system dialog, then the device is registered. */
export async function turnOnOrderAlerts(token: string, locale: string): Promise<boolean> {
  return (await registerPushDevice(token, locale, { prompt: true })) !== undefined;
}
