import type { SellerStore, SellerStoreDraft } from "../../api/sellerStore";

/** Shipping deadline choices in business days (S-05 default is 2). */
export const SHIP_BY_CHOICES: readonly number[] = [1, 2, 3, 4, 5, 6, 7];

export const MAX_FEE_KRW = 100_000;
export const MAX_THRESHOLD_KRW = 10_000_000;
export const MAX_INTRO_CHARS = 2_000;
export const MAX_ADDRESS_CHARS = 300;
const MOBILE = /^01\d{8,9}$/;

/** Empty settings for a seller who has never saved (the API answers with these defaults too). */
export const EMPTY_STORE: SellerStoreDraft = {
  introKo: "",
  shippingFeeKrw: 0,
  freeShippingMinKrw: null,
  returnAddress: "",
  returnFeeKrw: 0,
  alimtalkPhone: "",
  shipByBusinessDays: 2,
};

/** Editable part of a saved store. An absent response (demo mode) falls back to the defaults. */
export function toDraft(store: SellerStore | null | undefined): SellerStoreDraft {
  if (!store) return EMPTY_STORE;
  return {
    introKo: store.introKo,
    shippingFeeKrw: store.shippingFeeKrw,
    freeShippingMinKrw: store.freeShippingMinKrw,
    returnAddress: store.returnAddress,
    returnFeeKrw: store.returnFeeKrw,
    alimtalkPhone: store.alimtalkPhone,
    shipByBusinessDays: store.shipByBusinessDays,
  };
}

export type StoreError =
  | "feeInvalid"
  | "thresholdInvalid"
  | "shipByInvalid"
  | "phoneInvalid"
  | "addressTooLong"
  | "introTooLong";

/** Client-side checks mirroring StoreSettingsService. Returns i18n keys under sellerStore.errors.*. */
export function validateStoreDraft(d: SellerStoreDraft): StoreError[] {
  const errors: StoreError[] = [];
  if (!Number.isInteger(d.shippingFeeKrw) || d.shippingFeeKrw < 0 || d.shippingFeeKrw > MAX_FEE_KRW) errors.push("feeInvalid");
  if (d.freeShippingMinKrw !== null && (!Number.isInteger(d.freeShippingMinKrw) || d.freeShippingMinKrw < 1 || d.freeShippingMinKrw > MAX_THRESHOLD_KRW)) {
    errors.push("thresholdInvalid");
  }
  if (!SHIP_BY_CHOICES.includes(d.shipByBusinessDays)) errors.push("shipByInvalid");
  if (d.alimtalkPhone !== "" && !MOBILE.test(normalizePhone(d.alimtalkPhone))) errors.push("phoneInvalid");
  if (d.returnAddress.trim().length > MAX_ADDRESS_CHARS) errors.push("addressTooLong");
  if (d.introKo.trim().length > MAX_INTRO_CHARS) errors.push("introTooLong");
  return errors;
}

/** Spaces and hyphens typed by hand are dropped before the check and before saving. */
export const normalizePhone = (raw: string): string => raw.replace(/[\s-]/g, "");

/** Whole-number text input: non-digits dropped, blank is 0. */
export const digitsToNumber = (raw: string): number => Number(raw.replace(/\D/g, "")) || 0;

/** Request body: trimmed text, normalized phone, blank threshold means none. */
export function toSaveBody(d: SellerStoreDraft): SellerStoreDraft {
  return {
    ...d,
    introKo: d.introKo.trim(),
    returnAddress: d.returnAddress.trim(),
    alimtalkPhone: normalizePhone(d.alimtalkPhone),
  };
}
