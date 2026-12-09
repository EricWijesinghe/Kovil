import { apiRequest } from "../../api/client";

/** Mirrors backend StoreSettingsView. Money is whole KRW; freeShippingMinKrw null means no threshold. */
export interface StoreSettings {
  introKo: string;
  introEn: string;
  shippingFeeKrw: number;
  freeShippingMinKrw: number | null;
  returnAddress: string;
  returnFeeKrw: number;
  alimtalkPhone: string;
  shipByBusinessDays: number;
  updatedAt: string | null;
}

/** Mirrors backend StoreSettingsDraft (full replacement). */
export interface StoreSettingsDraft {
  introKo: string;
  shippingFeeKrw: number;
  freeShippingMinKrw: number | null;
  returnAddress: string;
  returnFeeKrw: number;
  alimtalkPhone: string;
  shipByBusinessDays: number;
}

export const getStoreSettings = (token: string | undefined) =>
  apiRequest<StoreSettings>("/v1/seller/store", { token });

export const putStoreSettings = (token: string | undefined, body: StoreSettingsDraft) =>
  apiRequest<StoreSettings>("/v1/seller/store", { method: "PUT", token, body });
