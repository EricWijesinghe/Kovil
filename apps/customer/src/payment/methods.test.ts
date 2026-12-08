import { describe, expect, it } from "vitest";
import { pgFeePercent, toSelection } from "./methods";

describe("toSelection", () => {
  it("maps both card codes to the standard CARD path", () => {
    expect(toSelection("KOREAN_CARD")).toEqual({ method: "CARD" });
    expect(toSelection("OVERSEAS_CARD")).toEqual({ method: "CARD" });
  });

  it("maps bank transfer to virtual account and easy pays to their provider", () => {
    expect(toSelection("BANK_TRANSFER")).toEqual({ method: "VIRTUAL_ACCOUNT" });
    expect(toSelection("KAKAO_PAY")).toEqual({ method: "EASY_PAY", provider: "KAKAOPAY" });
    expect(toSelection("NAVER_PAY")).toEqual({ method: "EASY_PAY", provider: "NAVERPAY" });
    expect(toSelection("TOSS_PAY")).toEqual({ method: "EASY_PAY", provider: "TOSSPAY" });
  });

  it("rejects PayPal, which stays hidden until P2-03", () => {
    expect(() => toSelection("PAYPAL")).toThrow("PAYPAL_NOT_AVAILABLE");
  });
});

describe("pgFeePercent", () => {
  it("formats basis points as one-decimal percent", () => {
    expect(pgFeePercent(300)).toBe("3.0%");
    expect(pgFeePercent(250)).toBe("2.5%");
    expect(pgFeePercent(0)).toBe("0.0%");
  });
});
