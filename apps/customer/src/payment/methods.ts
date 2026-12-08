/** Payment choice at checkout. The server stays method-agnostic: Toss reports the method on confirm. */
export type EasyPayProvider = "TOSSPAY" | "KAKAOPAY" | "NAVERPAY";

export type PaySelection =
  | { method: "CARD" }
  | { method: "VIRTUAL_ACCOUNT" }
  | { method: "EASY_PAY"; provider: EasyPayProvider };

/** Checkout method codes from GET /v1/payments/methods (payment_method_setting). */
export type PayMethodCode =
  | "KOREAN_CARD"
  | "OVERSEAS_CARD"
  | "BANK_TRANSFER"
  | "KAKAO_PAY"
  | "NAVER_PAY"
  | "TOSS_PAY"
  | "PAYPAL";

export const DEFAULT_PAY_SELECTION: PaySelection = { method: "CARD" };

/** Foreign cards use the standard CARD path; the two card codes differ only in the label. */
export const toSelection = (code: PayMethodCode): PaySelection => {
  switch (code) {
    case "KOREAN_CARD":
    case "OVERSEAS_CARD":
      return { method: "CARD" };
    case "BANK_TRANSFER":
      return { method: "VIRTUAL_ACCOUNT" };
    case "KAKAO_PAY":
      return { method: "EASY_PAY", provider: "KAKAOPAY" };
    case "NAVER_PAY":
      return { method: "EASY_PAY", provider: "NAVERPAY" };
    case "TOSS_PAY":
      return { method: "EASY_PAY", provider: "TOSSPAY" };
    case "PAYPAL":
      throw new Error("PAYPAL_NOT_AVAILABLE");
  }
};

/** PG pass-through fee in basis points to a display percent, e.g. 300 -> "3.0%". */
export const pgFeePercent = (bp: number): string => `${(bp / 100).toFixed(1)}%`;
