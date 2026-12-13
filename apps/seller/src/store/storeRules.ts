import type { StoreSettingsDraft } from "./storeApi";

/** Mirrors StoreSettingsService limits. The server stays the authority; these only give instant feedback. */
export const STORE_LIMITS = {
  maxFeeKrw: 100_000,
  maxThresholdKrw: 10_000_000,
  maxIntroChars: 2000,
  maxAddressChars: 300,
} as const;

export type StoreField = "introKo" | "shippingFeeKrw" | "freeShippingMinKrw" | "returnAddress" | "returnFeeKrw" | "alimtalkPhone";

export type StoreErrors = Partial<Record<StoreField, string>>;

const MOBILE = /^01[0-9]{8,9}$/;

/** Strips spaces and hyphens, as the server does. Empty means no AlimTalk number. */
export const normalizePhone = (raw: string): string => raw.replace(/[\s-]/g, "");

const feeError = (value: number, max: number): boolean => !Number.isInteger(value) || value < 0 || value > max;

/** Returns one message key per invalid field (empty object when the draft is valid). */
export function validateStoreDraft(draft: StoreSettingsDraft): StoreErrors {
  const errors: StoreErrors = {};
  if (draft.introKo.trim().length > STORE_LIMITS.maxIntroChars) errors.introKo = "tooLong";
  if (feeError(draft.shippingFeeKrw, STORE_LIMITS.maxFeeKrw)) errors.shippingFeeKrw = "feeRange";
  if (draft.freeShippingMinKrw !== null && (!Number.isInteger(draft.freeShippingMinKrw) || draft.freeShippingMinKrw < 1 || draft.freeShippingMinKrw > STORE_LIMITS.maxThresholdKrw)) {
    errors.freeShippingMinKrw = "thresholdRange";
  }
  if (draft.returnAddress.trim().length > STORE_LIMITS.maxAddressChars) errors.returnAddress = "tooLong";
  if (feeError(draft.returnFeeKrw, STORE_LIMITS.maxFeeKrw)) errors.returnFeeKrw = "feeRange";
  const phone = normalizePhone(draft.alimtalkPhone);
  if (phone !== "" && !MOBILE.test(phone)) errors.alimtalkPhone = "phone";
  return errors;
}
