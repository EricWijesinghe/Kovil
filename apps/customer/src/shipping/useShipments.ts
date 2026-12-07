import { useCallback, useEffect, useState } from "react";
import { listMyOrderShipments, type ShipmentView } from "../api/shipping";

export type ShipmentsState =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; shipments: ShipmentView[] };

/** Loads waybills and tracking status for one order. */
export function useShipments(token: string | undefined, orderId: string): { state: ShipmentsState; reload: () => void } {
  const [state, setState] = useState<ShipmentsState>({ status: "loading" });

  const reload = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    listMyOrderShipments(token, orderId)
      .then((shipments) => setState({ status: "ready", shipments }))
      .catch(() => setState({ status: "error" }));
  }, [token, orderId]);

  useEffect(reload, [reload]);
  return { state, reload };
}
