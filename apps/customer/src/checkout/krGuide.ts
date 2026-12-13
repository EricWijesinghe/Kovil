import type { PayMethodCode } from "../payment/methods";

/** One "what to tap" step (c-kr-guide). `kr` is the label the Korean PG screen shows, kept untranslated on purpose. */
export interface KrGuideStep {
  readonly n: number;
  readonly kr: string;
  readonly labelKey: string;
  readonly hintKey: string;
}

export const KR_GUIDE_STEPS: readonly KrGuideStep[] = [
  { n: 1, kr: "전체 동의", labelKey: "payment.krGuide.step1", hintKey: "payment.krGuide.step1Hint" },
  { n: 2, kr: "휴대폰 번호", labelKey: "payment.krGuide.step2", hintKey: "payment.krGuide.step2Hint" },
  { n: 3, kr: "인증번호", labelKey: "payment.krGuide.step3", hintKey: "payment.krGuide.step3Hint" },
  { n: 4, kr: "결제하기", labelKey: "payment.krGuide.step4", hintKey: "payment.krGuide.step4Hint" },
];

/** Korean card and bank transfer open a Korean-language verification, so the English guide comes first (C-42). */
export const needsKrGuide = (code: PayMethodCode | null): boolean => code === "KOREAN_CARD" || code === "BANK_TRANSFER";

/** Help-chip lines over the Korean PG (c-kr-pg): "전체 동의 · Agree to all". */
export const krHelpLines = (t: (key: string) => string): string[] =>
  KR_GUIDE_STEPS.map((s) => `${s.n}. ${s.kr} · ${t(s.labelKey)}`);
