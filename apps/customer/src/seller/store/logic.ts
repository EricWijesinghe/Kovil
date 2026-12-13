import type { StoreSettings, StoreSettingsDraft } from "../../api/sellerStore";

/** Mirrors StoreSettingsService limits. The server stays the authority; this only gives early errors. */
export const STORE_LIMITS = {
  introMax: 2000,
  addressMax: 300,
  feeMax: 100_000,
  thresholdMax: 10_000_000,
  dispatchMin: 1,
  dispatchMax: 7,
} as const;

export const DISPATCH_DAY_OPTIONS = Array.from({ length: STORE_LIMITS.dispatchMax }, (_, i) => i + 1);

/** Text form state. Money fields are digit strings so the inputs stay simple. */
export interface StoreForm {
  introKo: string;
  shippingFee: string;
  freeShippingMin: string;
  returnAddress: string;
  returnFee: string;
  dispatchDays: number;
  alimtalkPhone: string;
}

export type StoreActionResult<T = void> = { ok: true; value: T } | { ok: false; errorKey: string };

export interface StoreApi {
  update(draft: StoreSettingsDraft): Promise<StoreSettings>;
}

export const toForm = (s: StoreSettings): StoreForm => ({
  introKo: s.introKo,
  shippingFee: String(s.shippingFeeKrw),
  freeShippingMin: s.freeShippingMinKrw === null ? "" : String(s.freeShippingMinKrw),
  returnAddress: s.returnAddress,
  returnFee: String(s.returnFeeKrw),
  dispatchDays: s.dispatchDeadlineDays,
  alimtalkPhone: s.alimtalkPhone,
});

/** Digits only; blank reads as 0. Matches the digit-only inputs. */
const whole = (raw: string): number => Number(raw.replace(/\D/g, "")) || 0;

/** The phone number is sent without spaces or hyphens, as the server expects. */
export const normalisePhone = (raw: string): string => raw.replace(/[\s-]/g, "");

/** Error keys under sellerStore.errors.*; empty means the form may be saved. */
export function validateStoreForm(f: StoreForm): string[] {
  const errors: string[] = [];
  if (f.introKo.trim().length > STORE_LIMITS.introMax) errors.push("introTooLong");
  if (f.returnAddress.trim().length > STORE_LIMITS.addressMax) errors.push("addressTooLong");
  if (whole(f.shippingFee) > STORE_LIMITS.feeMax) errors.push("feeInvalid");
  if (whole(f.returnFee) > STORE_LIMITS.feeMax) errors.push("returnFeeInvalid");
  const threshold = f.freeShippingMin.trim();
  if (threshold !== "" && (whole(threshold) < 1 || whole(threshold) > STORE_LIMITS.thresholdMax)) errors.push("thresholdInvalid");
  if (f.dispatchDays < STORE_LIMITS.dispatchMin || f.dispatchDays > STORE_LIMITS.dispatchMax) errors.push("dispatchInvalid");
  const phone = normalisePhone(f.alimtalkPhone);
  if (phone !== "" && !/^01[0-9]{8,9}$/.test(phone)) errors.push("phoneInvalid");
  return errors.map((e) => `sellerStore.errors.${e}`);
}

export function toDraft(f: StoreForm): StoreSettingsDraft {
  const threshold = f.freeShippingMin.trim();
  return {
    introKo: f.introKo.trim(),
    shippingFeeKrw: whole(f.shippingFee),
    freeShippingMinKrw: threshold === "" ? null : whole(threshold),
    returnAddress: f.returnAddress.trim(),
    returnFeeKrw: whole(f.returnFee),
    dispatchDeadlineDays: f.dispatchDays,
    alimtalkPhone: normalisePhone(f.alimtalkPhone),
  };
}

/** English copy when the provider has produced it, otherwise the Korean original. */
export const introForDisplay = (s: Pick<StoreSettings, "introKo" | "introEn">): string => s.introEn || s.introKo;

/** Validates, then saves. Returns the saved settings or the first error key. */
export async function runSaveStore(api: StoreApi, form: StoreForm): Promise<StoreActionResult<StoreSettings>> {
  const [problem] = validateStoreForm(form);
  if (problem) return { ok: false, errorKey: problem };
  try {
    return { ok: true, value: await api.update(toDraft(form)) };
  } catch {
    return { ok: false, errorKey: "sellerStore.errors.saveFailed" };
  }
}
