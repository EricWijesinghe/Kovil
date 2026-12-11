/** Payment choice at checkout. The server stays method-agnostic: Toss reports the method on confirm. */
export type EasyPayProvider = "TOSSPAY" | "KAKAOPAY" | "NAVERPAY";

export type PaySelection =
  | { method: "CARD" }
  | { method: "ACCOUNT_TRANSFER"; bank?: string | undefined }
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

/** Both card codes charge through the standard CARD path; the overseas-card distinction is kept by paymentNotice. */
export const toSelection = (code: PayMethodCode, bank?: string): PaySelection => {
  switch (code) {
    case "KOREAN_CARD":
    case "OVERSEAS_CARD":
      return { method: "CARD" };
    case "BANK_TRANSFER":
      // ADR-051: bank transfer is ACCOUNT_TRANSFER in MVP; virtual account is phase 2.
      return { method: "ACCOUNT_TRANSFER", bank };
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

/** Extra requestPayment fields for a selection. shortcut: accountTransfer.bank field name unverified against Toss docs, confirm before launch. */
export const selectionRequestFields = (selection: PaySelection): Record<string, unknown> => {
  if (selection.method === "EASY_PAY") return { easyPay: { provider: selection.provider } };
  if (selection.method === "ACCOUNT_TRANSFER" && selection.bank) return { accountTransfer: { bank: selection.bank } };
  return {};
};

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

/** Overseas-card notice lines (C-41): KRW charge, KRW refund and refund days always; 3-D Secure detail once expanded. */
export const overseasNoticeKeys = (expanded: boolean): string[] => [
  "payment.notice.krwCharge",
  "payment.notice.krwRefund",
  "payment.notice.refundDays",
  ...(expanded ? ["payment.notice.threeDs"] : []),
];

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

/** Method for a resumed payment: the last one the buyer chose. PayPal is not live, so it falls back to card. */
export const resumeSelection = (lastUsed: PayMethodCode | null): PaySelection =>
  lastUsed && lastUsed !== "PAYPAL" ? toSelection(lastUsed) : DEFAULT_PAY_SELECTION;

/** PG pass-through fee in basis points to a display percent, e.g. 300 -> "3.0%". */
export const pgFeePercent = (bp: number): string => `${(bp / 100).toFixed(1)}%`;

/** Overseas card is the default when the server offers it (P1-6); otherwise the server's preselection. */
export const defaultMethod = (
  methods: readonly { method: PayMethodCode }[],
  preselected: PayMethodCode | null,
): PayMethodCode | null => (methods.some((m) => m.method === "OVERSEAS_CARD") ? "OVERSEAS_CARD" : preselected);
