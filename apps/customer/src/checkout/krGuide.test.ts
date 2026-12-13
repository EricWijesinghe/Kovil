import { describe, expect, it } from "vitest";
import { KR_GUIDE_STEPS, krHelpLines, needsKrGuide } from "./krGuide";

describe("needsKrGuide", () => {
  it("is true for Korean card and bank transfer only", () => {
    expect(needsKrGuide("KOREAN_CARD")).toBe(true);
    expect(needsKrGuide("BANK_TRANSFER")).toBe(true);
    expect(needsKrGuide("OVERSEAS_CARD")).toBe(false);
    expect(needsKrGuide(null)).toBe(false);
  });
});

describe("KR_GUIDE_STEPS", () => {
  it("has the four prototype steps in order", () => {
    expect(KR_GUIDE_STEPS.map((s) => s.kr)).toEqual(["전체 동의", "휴대폰 번호", "인증번호", "결제하기"]);
  });
});

describe("krHelpLines", () => {
  it("pairs each Korean label with its English label", () => {
    const t = (k: string) => `<${k}>`;
    expect(krHelpLines(t)[0]).toBe("1. 전체 동의 · <payment.krGuide.step1>");
    expect(krHelpLines(t)).toHaveLength(4);
  });
});
