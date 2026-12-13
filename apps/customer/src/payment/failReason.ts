/** Translated reason for a PG fail redirect (c-pay-fail, C-43). Raw PG text is never shown. */
export type FailReason = "overseasBlocked" | "limit" | "threeDs" | "expired" | "canceled" | "declined" | "other";

const BY_CODE: Readonly<Record<string, FailReason>> = {
  REJECT_CARD_COMPANY: "overseasBlocked",
  NOT_SUPPORTED_CARD_TYPE: "overseasBlocked",
  EXCEED_MAX_DAILY_PAYMENT_COUNT: "limit",
  EXCEED_MAX_PAYMENT_AMOUNT: "limit",
  EXCEED_MAX_DAILY_PAYMENT_AMOUNT: "limit",
  EXCEED_MAX_MONTHLY_PAYMENT_AMOUNT: "limit",
  EXCEED_MAX_AMOUNT: "limit",
  EXCEED_MAX_ONE_DAY_WITHDRAW_AMOUNT: "limit",
  NOT_ENOUGH_BALANCE: "limit",
  INVALID_PASSWORD: "threeDs",
  INVALID_CARD_EXPIRATION: "expired",
  INVALID_STOPPED_CARD: "expired",
  INVALID_CARD_LOST_OR_STOLEN: "expired",
  PAY_PROCESS_CANCELED: "canceled",
  PAY_PROCESS_ABORTED: "canceled",
  USER_CANCEL: "canceled",
  REJECT_ACCOUNT_PAYMENT: "declined",
  REJECT_CARD_PAYMENT: "declined",
  INVALID_CARD_NUMBER: "declined",
};

/** Authentication failures (3-D Secure, card auth) share one reason whatever the exact code. */
const AUTH_CODE = /3DS|AUTH/;

export const failReason = (code: string | null | undefined): FailReason => {
  if (!code) return "other";
  return BY_CODE[code] ?? (AUTH_CODE.test(code) ? "threeDs" : "other");
};

/** "Other reasons we may show" line (prototype c-pay-fail + IR 고-07 "didn't get the code"). The shown reason is left out. */
const OTHER_REASONS = ["limit", "threeDs", "expired", "noCode"] as const;
export type OtherReason = (typeof OTHER_REASONS)[number];

export const otherReasons = (shown: FailReason): OtherReason[] => OTHER_REASONS.filter((r) => r !== shown);

/** Methods offered after a failure: the overseas card again, a Korean card, or bank transfer. */
export const FAIL_ALTERNATIVES = ["OVERSEAS_CARD", "KOREAN_CARD", "BANK_TRANSFER"] as const;
