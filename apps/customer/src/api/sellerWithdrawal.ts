import type { components } from "@kovil/api/schema";
import { apiRequest } from "./client";

/** Contract: /v1/seller/withdrawal (generated from packages/api openapi.yaml, SellerWithdrawal). */
export type WithdrawalView = components["schemas"]["SellerWithdrawal"];

export const getWithdrawal = (token: string) =>
  apiRequest<WithdrawalView>("/v1/seller/withdrawal", { token });

export const requestWithdrawal = (token: string) =>
  apiRequest<WithdrawalView>("/v1/seller/withdrawal", { method: "POST", token });
