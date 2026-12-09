/** Toss fail codes that mean the card or account was refused (translated to one of three reasons). */
const CARD_CODES = ["REJECT_CARD_COMPANY", "INVALID_CARD_NUMBER", "NOT_SUPPORTED_CARD_TYPE", "INVALID_STOPPED_CARD", "INVALID_CARD_EXPIRATION", "INVALID_CARD_COMPANY", "BELOW_MINIMUM_AMOUNT"];
/** Toss fail codes caused by a limit (daily count, amount or balance). */
const LIMIT_CODES = ["EXCEED_MAX_DAILY_PAYMENT_COUNT", "EXCEED_MAX_AMOUNT", "EXCEED_MAX_DAILY_PAYMENT_AMOUNT", "EXCEED_MAX_ONE_DAY_WITHDRAW_AMOUNT", "NOT_ENOUGH_BALANCE"];

export type FailReasonKey = "order.failReason.card" | "order.failReason.limit" | "order.failReason.other";

/** Maps the PG fail code from the redirect to a translated reason key. Raw PG text is never shown. */
export const failReasonKey = (code: string | undefined): FailReasonKey => {
  if (code && CARD_CODES.includes(code)) return "order.failReason.card";
  if (code && LIMIT_CODES.includes(code)) return "order.failReason.limit";
  return "order.failReason.other";
};
