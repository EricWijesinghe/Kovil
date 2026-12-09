import type { StoreSettings, StoreSettingsDraft } from "./storeApi";

/** Editable store settings as typed: money fields stay strings until parsed. */
export interface StoreForm {
  introKo: string;
  shippingFee: string;
  freeShippingOn: boolean;
  freeShippingMin: string;
  returnAddress: string;
  returnFee: string;
  alimtalkPhone: string;
  shipByDays: number;
}

/** Limits mirror backend StoreSettingsService and the seller_store_settings CHECK constraints. */
export const STORE_LIMITS = {
  introChars: 2000,
  addressChars: 300,
  feeMax: 100_000,
  thresholdMax: 10_000_000,
  shipByMin: 1,
  shipByMax: 5,
} as const;

export const SHIP_BY_OPTIONS = [1, 2, 3, 4, 5] as const;

const digitsOnly = (raw: string): string => raw.replace(/\D/g, "");

const formatMoney = (value: number | null): string => (value === null || value === 0 ? "" : String(value));

export function formFromSettings(s: StoreSettings): StoreForm {
  return {
    introKo: s.introKo,
    shippingFee: formatMoney(s.shippingFeeKrw),
    freeShippingOn: s.freeShippingMinKrw !== null,
    freeShippingMin: formatMoney(s.freeShippingMinKrw),
    returnAddress: s.returnAddress,
    returnFee: formatMoney(s.returnFeeKrw),
    alimtalkPhone: s.alimtalkPhone,
    shipByDays: s.shipByBusinessDays,
  };
}

/** Phone numbers are sent without spaces or hyphens, as the server stores them. */
const cleanPhone = (raw: string): string => raw.replace(/[\s-]/g, "");

export function draftFromForm(f: StoreForm): StoreSettingsDraft {
  return {
    introKo: f.introKo.trim(),
    shippingFeeKrw: Number(digitsOnly(f.shippingFee) || 0),
    freeShippingMinKrw: f.freeShippingOn ? Number(digitsOnly(f.freeShippingMin) || 0) : null,
    returnAddress: f.returnAddress.trim(),
    returnFeeKrw: Number(digitsOnly(f.returnFee) || 0),
    alimtalkPhone: cleanPhone(f.alimtalkPhone),
    shipByBusinessDays: f.shipByDays,
  };
}

/** Error keys under sellerStore.errors.*; empty means the form may be saved. */
export function storeFormErrors(f: StoreForm): string[] {
  const errors: string[] = [];
  if (f.introKo.trim().length > STORE_LIMITS.introChars) errors.push("introTooLong");
  if (f.returnAddress.trim().length > STORE_LIMITS.addressChars) errors.push("addressTooLong");
  const fee = Number(digitsOnly(f.shippingFee) || 0);
  const returnFee = Number(digitsOnly(f.returnFee) || 0);
  if (fee > STORE_LIMITS.feeMax || returnFee > STORE_LIMITS.feeMax) errors.push("feeRange");
  if (f.freeShippingOn) {
    const min = Number(digitsOnly(f.freeShippingMin) || 0);
    if (min < 1 || min > STORE_LIMITS.thresholdMax) errors.push("thresholdRange");
  }
  const phone = cleanPhone(f.alimtalkPhone);
  if (phone !== "" && !/^01[0-9]{8,9}$/.test(phone)) errors.push("phone");
  if (f.shipByDays < STORE_LIMITS.shipByMin || f.shipByDays > STORE_LIMITS.shipByMax) errors.push("shipBy");
  return errors;
}
