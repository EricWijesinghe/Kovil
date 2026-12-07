import { apiRequest } from "./client";

/** Mirrors ShipmentStatus in packages/api/openapi.yaml. */
export type ShipmentStatus = "REGISTERED" | "IN_TRANSIT" | "OUT_FOR_DELIVERY" | "DELIVERED" | "EXCEPTION";

/** Mirrors ShipmentView in packages/api/openapi.yaml. */
export interface ShipmentView {
  id: string;
  carrier: string;
  trackingNo: string;
  status: ShipmentStatus;
  deliveredAt?: string | null;
}

export const listMyOrderShipments = (token: string, orderId: string) =>
  apiRequest<ShipmentView[]>(`/v1/orders/${encodeURIComponent(orderId)}/shipments`, { token });
