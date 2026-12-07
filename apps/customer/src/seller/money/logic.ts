import type { KycStatus } from "../../api/sellerMoney";

export type PayoutDraft = { bankCode: string; accountNo: string };
export type PayoutDraftError = "bankCodeInvalid" | "accountInvalid";

const BANK_CODE_RE = /^[0-9]{3}$/; // contract: PayoutAccountRequest.bankCode
const ACCOUNT_RE = /^[0-9]{6,20}$/; // contract: PayoutAccountRequest.accountNo

/** Strips the spaces and hyphens people type into account numbers before the contract check. */
export function normalizePayoutDraft(d: PayoutDraft): PayoutDraft {
  return { bankCode: d.bankCode.replace(/\s/g, ""), accountNo: d.accountNo.replace(/[\s-]/g, "") };
}

/** Returns i18n-ready error codes (sellerMoney.account.error.<code>); empty array means valid. */
export function validatePayoutDraft(d: PayoutDraft): PayoutDraftError[] {
  const n = normalizePayoutDraft(d);
  const errors: PayoutDraftError[] = [];
  if (!BANK_CODE_RE.test(n.bankCode)) errors.push("bankCodeInvalid");
  if (!ACCOUNT_RE.test(n.accountNo)) errors.push("accountInvalid");
  return errors;
}

/** ISO timestamp to calendar date (YYYY-MM-DD); string slicing avoids Intl gaps on Hermes. */
export function isoDate(iso: string | undefined | null): string {
  return iso ? iso.slice(0, 10) : "";
}

export function kycKey(kyc: KycStatus): string {
  return `sellerMoney.kyc.${kyc}`;
}
