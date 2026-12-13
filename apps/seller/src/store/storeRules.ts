import type { StoreSettingsDraft } from "./storeApi";

/** Mirrors StoreSettingsService limits. The server stays the authority; these only give instant feedback. */
export const STORE_LIMITS = {
  minDispatchDays: 2,
  maxDispatchDays: 7,
  maxFeeKrw: 100_000,
  maxThresholdKrw: 10_000_000,
  maxIntroChars: 2000,
  maxAddressChars: 300,
} as const;

export type StoreField = "introKo" | "shippingFeeKrw" | "freeShippingMinKrw" | "returnAddress" | "returnFeeKrw" | "alimtalkPhone" | "dispatchDeadlineDays";

/** Select options for 발송 기한: 결제완료 후 2~7영업일 (StoreSettingsService DEFAULT/MAX). */
export const DISPATCH_DAY_OPTIONS: readonly number[] = Array.from(
  { length: STORE_LIMITS.maxDispatchDays - STORE_LIMITS.minDispatchDays + 1 },
  (_, i) => STORE_LIMITS.minDispatchDays + i,
);

/** KFTC bank codes for 정산 계좌, Korean names. */
export const BANKS: readonly { readonly code: string; readonly name: string }[] = [
  { code: "004", name: "KB국민은행" },
  { code: "088", name: "신한은행" },
  { code: "020", name: "우리은행" },
  { code: "081", name: "하나은행" },
  { code: "011", name: "NH농협은행" },
  { code: "003", name: "IBK기업은행" },
  { code: "090", name: "카카오뱅크" },
  { code: "092", name: "토스뱅크" },
  { code: "089", name: "케이뱅크" },
  { code: "023", name: "SC제일은행" },
  { code: "027", name: "한국씨티은행" },
  { code: "002", name: "KDB산업은행" },
  { code: "007", name: "수협은행" },
  { code: "031", name: "iM뱅크(대구)" },
  { code: "032", name: "부산은행" },
  { code: "039", name: "경남은행" },
  { code: "034", name: "광주은행" },
  { code: "037", name: "전북은행" },
  { code: "035", name: "제주은행" },
  { code: "045", name: "새마을금고" },
  { code: "048", name: "신협" },
  { code: "071", name: "우체국" },
];

export const bankName = (code: string): string => BANKS.find((b) => b.code === code)?.name ?? code;

/** Mirrors AccountRequest: 3-digit bank code, 6-20 digits (hyphens and spaces are stripped first). */
export function payoutAccountError(bankCode: string, rawAccountNo: string): "bank" | "account" | null {
  if (!/^[0-9]{3}$/.test(bankCode)) return "bank";
  if (!/^[0-9]{6,20}$/.test(normalizeAccountNo(rawAccountNo))) return "account";
  return null;
}

export const normalizeAccountNo = (raw: string): string => raw.replace(/[\s-]/g, "");

/** True while payouts still wait on the 24 h hold after a new or changed account. */
export const holdActive = (holdEndsAt: string, now: Date): boolean => new Date(holdEndsAt).getTime() > now.getTime();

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
  const days = draft.dispatchDeadlineDays;
  if (!Number.isInteger(days) || days < STORE_LIMITS.minDispatchDays || days > STORE_LIMITS.maxDispatchDays) {
    errors.dispatchDeadlineDays = "dispatchRange";
  }
  return errors;
}
