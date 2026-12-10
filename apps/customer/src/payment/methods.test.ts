import { describe, expect, it } from "vitest";
import { orderMethods, overseasNoticeKeys, paymentNotice, pgFeePercent, toSelection, type PayMethodCode } from "./methods";

describe("toSelection", () => {
  it("maps both card codes to the standard CARD path", () => {
    expect(toSelection("KOREAN_CARD")).toEqual({ method: "CARD" });
    expect(toSelection("OVERSEAS_CARD")).toEqual({ method: "CARD" });
  });

  it("maps bank transfer to account transfer (ADR-051) and easy pays to their provider", () => {
    expect(toSelection("BANK_TRANSFER", "004")).toEqual({ method: "ACCOUNT_TRANSFER", bank: "004" });
    expect(toSelection("BANK_TRANSFER")).toEqual({ method: "ACCOUNT_TRANSFER", bank: undefined });
    expect(toSelection("KAKAO_PAY")).toEqual({ method: "EASY_PAY", provider: "KAKAOPAY" });
    expect(toSelection("NAVER_PAY")).toEqual({ method: "EASY_PAY", provider: "NAVERPAY" });
    expect(toSelection("TOSS_PAY")).toEqual({ method: "EASY_PAY", provider: "TOSSPAY" });
  });

  it("rejects PayPal, which stays hidden until P2-03", () => {
    expect(() => toSelection("PAYPAL")).toThrow("PAYPAL_NOT_AVAILABLE");
  });
});

describe("paymentNotice", () => {
  it("returns the KRW box for overseas cards, the Korean ID line for Korean cards, the bank line for transfer", () => {
    expect(paymentNotice("OVERSEAS_CARD")).toBe("OVERSEAS_KRW");
    expect(paymentNotice("KOREAN_CARD")).toBe("KOREAN_ID");
    expect(paymentNotice("BANK_TRANSFER")).toBe("BANK");
  });

  it("shows no notice for easy pays or no selection", () => {
    expect(paymentNotice("KAKAO_PAY")).toBeNull();
    expect(paymentNotice(null)).toBeNull();
  });
});

describe("orderMethods", () => {
  it("puts the overseas card first and keeps the rest in prototype order", () => {
    const codes: PayMethodCode[] = ["TOSS_PAY", "BANK_TRANSFER", "KOREAN_CARD", "OVERSEAS_CARD"];
    const ordered = orderMethods(codes.map((method) => ({ method, pgFeeBp: null })));
    expect(ordered.map((m) => m.method)).toEqual(["OVERSEAS_CARD", "KOREAN_CARD", "BANK_TRANSFER", "TOSS_PAY"]);
  });

  it("does not mutate its input", () => {
    const input = [{ method: "KOREAN_CARD" as const }, { method: "OVERSEAS_CARD" as const }];
    orderMethods(input);
    expect(input[0]?.method).toBe("KOREAN_CARD");
  });
});

describe("pgFeePercent", () => {
  it("formats basis points as one-decimal percent", () => {
    expect(pgFeePercent(300)).toBe("3.0%");
    expect(pgFeePercent(250)).toBe("2.5%");
    expect(pgFeePercent(0)).toBe("0.0%");
  });
});

describe("overseasNoticeKeys", () => {
  it("always shows the KRW charge, KRW refund and refund-days lines, before expansion", () => {
    expect(overseasNoticeKeys(false)).toEqual([
      "payment.notice.krwCharge",
      "payment.notice.krwRefund",
      "payment.notice.refundDays",
    ]);
  });

  it("adds the 3-D Secure detail when expanded", () => {
    expect(overseasNoticeKeys(true)).toEqual([
      "payment.notice.krwCharge",
      "payment.notice.krwRefund",
      "payment.notice.refundDays",
      "payment.notice.threeDs",
    ]);
  });
});
