import { apiRequest } from "../api/client";
import { API_BASE_URL } from "../api/config";

/** Mirrors PurchaseConfirmation in docs/openapi-pending/confirm-receipts.yaml. */
export interface PurchaseConfirmation {
  orderId: string;
  confirmedSellerOrders: number;
}

/** Mirrors PaymentReceipt in docs/openapi-pending/confirm-receipts.yaml. */
export interface PaymentReceipt {
  paymentId: string;
  method: string;
  amountKrw: number;
  approvedAt?: string | null;
  status: string;
  cardReceiptUrl?: string | null;
  cashReceiptUrl?: string | null;
}

export const confirmMyPurchase = (token: string, orderId: string) =>
  apiRequest<PurchaseConfirmation>(`/v1/orders/${encodeURIComponent(orderId)}/confirm`, { method: "POST", token });

export const listMyReceipts = (token: string, orderId: string) =>
  apiRequest<PaymentReceipt[]>(`/v1/orders/${encodeURIComponent(orderId)}/receipts`, { token });

/** Statement HTML endpoint. Opening it in a browser does not carry the bearer token; see wiring note. */
export const statementUrl = (orderId: string) => `${API_BASE_URL}/v1/orders/${encodeURIComponent(orderId)}/statement`;
