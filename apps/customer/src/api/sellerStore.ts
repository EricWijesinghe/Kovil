import { apiRequest } from "./client";

/** Contract: /v1/seller/store (StoreSettingsController, S-05). Money in whole KRW. */
export interface StoreSettings {
  introKo: string;
  /** Empty while the translation provider is dormant; the screen then shows the Korean text. */
  introEn: string;
  shippingFeeKrw: number;
  freeShippingMinKrw: number | null;
  returnAddress: string;
  returnFeeKrw: number;
  alimtalkPhone: string;
  dispatchDeadlineDays: number;
  updatedAt: string | null;
}

export type StoreSettingsDraft = Omit<StoreSettings, "introEn" | "updatedAt">;

export const getStoreSettings = (token: string) => apiRequest<StoreSettings>("/v1/seller/store", { token });

export const updateStoreSettings = (token: string, body: StoreSettingsDraft) =>
  apiRequest<StoreSettings>("/v1/seller/store", { method: "PUT", token, body });
