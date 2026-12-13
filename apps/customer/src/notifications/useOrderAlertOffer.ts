import * as Notifications from "expo-notifications";
import { useEffect, useState } from "react";
import { Platform } from "react-native";
import { listMyOrders } from "../api/commerce";
import { isFirstOrder, shouldOfferOrderAlerts } from "./orderAlerts";

/**
 * True after the member's first order while notifications are not granted (native). Web handles first-order
 * alerts through the installed PWA (Add to Home Screen, web push) instead. A failed lookup hides the card.
 */
export function useOrderAlertOffer(token: string | undefined, placedId: string | null): boolean {
  const [offer, setOffer] = useState(false);
  useEffect(() => {
    if (!token || !placedId || Platform.OS === "web") return undefined;
    let live = true;
    Promise.all([listMyOrders(token), Notifications.getPermissionsAsync()])
      .then(([page, permission]) => {
        if (live) setOffer(shouldOfferOrderAlerts(isFirstOrder(page, placedId), permission.status ?? "undetermined"));
      })
      .catch(() => live && setOffer(false));
    return () => {
      live = false;
    };
  }, [token, placedId]);
  return offer;
}
