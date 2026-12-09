import { apiRequest } from "./client";

/** Contract: /v1/seller/withdrawal (seller SellerWithdrawalController). status ACTIVE or REQUESTED. */
export interface WithdrawalView {
  status: "ACTIVE" | "REQUESTED";
  requestedAt: string | null;
  openOrders: number;
  openClaims: number;
  openSettlementHolds: number;
  canRequest: boolean;
}

export const getWithdrawal = (token: string) =>
  apiRequest<WithdrawalView>("/v1/seller/withdrawal", { token });

export const requestWithdrawal = (token: string) =>
  apiRequest<WithdrawalView>("/v1/seller/withdrawal", { method: "POST", token });
