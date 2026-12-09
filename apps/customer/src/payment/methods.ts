/** Payment choice at checkout. The server stays method-agnostic: Toss reports the method on confirm. */
export type EasyPayProvider = "TOSSPAY" | "KAKAOPAY" | "NAVERPAY";

export type PaySelection =
  | { method: "CARD" }
  | { method: "TRANSFER" }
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

/** Both card codes charge through the standard CARD path; the overseas-card distinction is kept by paymentNotice. */
export const toSelection = (code: PayMethodCode): PaySelection => {
  switch (code) {
    case "KOREAN_CARD":
    case "OVERSEAS_CARD":
      return { method: "CARD" };
    case "BANK_TRANSFER":
      // Real-time bank transfer (계좌이체). Virtual account is phase 2 (improvement report 관-11).
      return { method: "TRANSFER" };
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

/** Korean-identity methods (Korean card, bank transfer): the buyer reads the English identity guide before the Korean PG step (C-42). */
export const needsKoreanIdGuide = (code: PayMethodCode | null): boolean =>
  code === "KOREAN_CARD" || code === "BANK_TRANSFER";

/** Selection for a resumed payment, which has no picker: the last-used method, card when unknown or not chargeable here. */
export const selectionFor = (code: PayMethodCode | null): PaySelection =>
  code === null || code === "PAYPAL" ? DEFAULT_PAY_SELECTION : toSelection(code);

/** Pre-payment notice under the picker: overseas cards show the KRW charge and refund box (C-41), Korean cards and bank transfer one line (C-42). */
export type PayNotice = "OVERSEAS_KRW" | "KOREAN_ID" | "BANK";

export const paymentNotice = (code: PayMethodCode | null): PayNotice | null => {
  switch (code) {
    case "OVERSEAS_CARD":
      return "OVERSEAS_KRW";
    case "KOREAN_CARD":
      return "KOREAN_ID";
    case "BANK_TRANSFER":
      return "BANK";
    default:
      return null;
  }
};

/** Checkout order: overseas card first (top-left), then Korean card, bank transfer, easy pays, PayPal. */
const METHOD_ORDER: readonly PayMethodCode[] = [
  "OVERSEAS_CARD",
  "KOREAN_CARD",
  "BANK_TRANSFER",
  "KAKAO_PAY",
  "NAVER_PAY",
  "TOSS_PAY",
  "PAYPAL",
];

export const orderMethods = <T extends { method: PayMethodCode }>(methods: readonly T[]): T[] =>
  [...methods].sort((a, b) => METHOD_ORDER.indexOf(a.method) - METHOD_ORDER.indexOf(b.method));

/** Reads ?method= from a deep link (fail screen's "Korean card" action). Unknown values are ignored. */
export const parseMethodParam = (raw: string | undefined): PayMethodCode | null =>
  METHOD_ORDER.find((code) => code === raw) ?? null;

/** PG pass-through fee in basis points to a display percent, e.g. 300 -> "3.0%". */
export const pgFeePercent = (bp: number): string => `${(bp / 100).toFixed(1)}%`;
