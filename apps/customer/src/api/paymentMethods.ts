import type { PayMethodCode } from "../payment/methods";
import { apiRequest } from "./client";

export type CheckoutMethodOption = { method: PayMethodCode; pgFeeBp: number | null };
export type CheckoutMethodList = {
  methods: CheckoutMethodOption[];
  lastUsed: PayMethodCode | null;
  preselected: PayMethodCode | null;
};

export const listPaymentMethods = (token: string) =>
  apiRequest<CheckoutMethodList>("/v1/payments/methods", { token });

export const rememberPaymentMethod = (token: string, method: PayMethodCode) =>
  apiRequest<void>("/v1/payments/methods/last-used", { method: "PUT", token, body: { method } });
