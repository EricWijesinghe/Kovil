import * as Notifications from "expo-notifications";
import { useEffect, useState } from "react";
import { Platform } from "react-native";
import { listMyOrders } from "../api/commerce";
import { isFirstOrder, shouldOfferOrderAlerts } from "./orderAlerts";

/** True after the member's first order while notifications are not yet granted. Native only (web push is not wired). */
export function useOrderAlertOffer(token: string | null | undefined, placed: boolean): boolean {
  const [offer, setOffer] = useState(false);
  useEffect(() => {
    if (!token || !placed || Platform.OS === "web") return undefined;
    let live = true;
    Promise.all([listMyOrders(token), Notifications.getPermissionsAsync()]).then(
      ([page, permission]) => {
        if (live) setOffer(shouldOfferOrderAlerts(isFirstOrder(page), permission.status ?? "undetermined"));
      },
      (e: unknown) => console.warn("order alert offer failed", e),
    );
    return () => {
      live = false;
    };
  }, [token, placed]);
  return offer;
}
