import type { components } from "@kovil/api/schema";
import { apiRequest } from "./client";
import type { SellerOrder } from "./commerceTypes";

// Sold-out cancel (S-23) and buyer cancel requests (S-24). Shapes mirror the openapi.yaml contract.
type Schemas = components["schemas"];
export type SoldOutRate = Schemas["SoldOutRate"];
export type CancelRequest = Omit<Schemas["CancelRequest"], "order"> & { order: SellerOrder };
export type SoldOutReasonCode = Schemas["SoldOutRequest"]["reasonCode"];
export type CancelRejectRequest = Schemas["CancelRejectRequest"];

const enc = encodeURIComponent;

export const sellerSoldOut = (token: string, id: string, reasonCode: SoldOutReasonCode) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${enc(id)}/sold-out`, { method: "POST", token, body: { reasonCode } });

export const getSellerSoldOutRate = (token: string) =>
  apiRequest<SoldOutRate>("/v1/seller/orders/sold-out-rate", { token });

export const listSellerCancelRequests = (token: string) =>
  apiRequest<CancelRequest[]>("/v1/seller/orders/cancel-requests", { token });

export const approveSellerCancelRequest = (token: string, requestId: string) =>
  apiRequest<CancelRequest>(`/v1/seller/orders/cancel-requests/${enc(requestId)}/approve`, { method: "POST", token });

export const rejectSellerCancelRequest = (token: string, requestId: string, body: CancelRejectRequest) =>
  apiRequest<CancelRequest>(`/v1/seller/orders/cancel-requests/${enc(requestId)}/reject`, { method: "POST", token, body });
