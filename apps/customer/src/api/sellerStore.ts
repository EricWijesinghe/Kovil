import { apiRequest } from "./client";

/** Contract: /v1/seller/store (StoreSettingsController). Money is whole KRW. */
export interface SellerStore {
  introKo: string;
  /** Automatic English copy; empty while the translation provider is dormant. */
  introEn: string;
  shippingFeeKrw: number;
  freeShippingMinKrw: number | null;
  returnAddress: string;
  returnFeeKrw: number;
  alimtalkPhone: string;
  /** Shipping deadline in business days after payment confirmation. */
  shipByBusinessDays: number;
  updatedAt: string;
}

/** Editable fields only: the server recomputes the English introduction. */
export type SellerStoreDraft = Omit<SellerStore, "introEn" | "updatedAt">;

export const getSellerStore = (token: string) => apiRequest<SellerStore>("/v1/seller/store", { token });

export const saveSellerStore = (token: string, body: SellerStoreDraft) =>
  apiRequest<SellerStore>("/v1/seller/store", { method: "PUT", token, body });
