import { apiRequest } from "./client";

/** Mirrors ShipmentStatus in packages/api/openapi.yaml. */
export type ShipmentStatus = "REGISTERED" | "IN_TRANSIT" | "OUT_FOR_DELIVERY" | "DELIVERED" | "EXCEPTION";

/** Mirrors ShipmentEvent in packages/api/openapi.yaml: one carrier scan, with its place when known. */
export interface ShipmentEventView {
  status: ShipmentStatus;
  occurredAt: string;
  location: string | null;
}

/** Mirrors ShipmentView in packages/api/openapi.yaml. */
export interface ShipmentView {
  id: string;
  carrier: string;
  trackingNo: string;
  status: ShipmentStatus;
  deliveredAt?: string | null;
  events: ShipmentEventView[];
}

export const listMyOrderShipments = (token: string, orderId: string) =>
  apiRequest<ShipmentView[]>(`/v1/orders/${encodeURIComponent(orderId)}/shipments`, { token });
