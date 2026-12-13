import { describe, expect, it } from "vitest";
import type { StoreSettingsDraft } from "./storeApi";
import { bankName, DISPATCH_DAY_OPTIONS, holdActive, normalizeAccountNo, normalizePhone, payoutAccountError, validateStoreDraft } from "./storeRules";

const valid: StoreSettingsDraft = {
  introKo: "매일 입기 좋은 울 아우터",
  shippingFeeKrw: 3000,
  freeShippingMinKrw: 50000,
  returnAddress: "서울 성동구 성수로 77",
  returnFeeKrw: 3000,
  alimtalkPhone: "010-2345-6789",
  dispatchDeadlineDays: 2,
};

describe("validateStoreDraft", () => {
  it("accepts a complete, in-range draft", () => {
    expect(validateStoreDraft(valid)).toEqual({});
  });

  it("allows no free-shipping threshold and no AlimTalk number", () => {
    expect(validateStoreDraft({ ...valid, freeShippingMinKrw: null, alimtalkPhone: "" })).toEqual({});
  });

  it("flags fees outside 0 to 100,000 and non-integers", () => {
    expect(validateStoreDraft({ ...valid, shippingFeeKrw: -1 })).toEqual({ shippingFeeKrw: "feeRange" });
    expect(validateStoreDraft({ ...valid, returnFeeKrw: 100_001 })).toEqual({ returnFeeKrw: "feeRange" });
    expect(validateStoreDraft({ ...valid, shippingFeeKrw: 2.5 })).toEqual({ shippingFeeKrw: "feeRange" });
  });

  it("flags a free-shipping threshold of zero or above 10,000,000", () => {
    expect(validateStoreDraft({ ...valid, freeShippingMinKrw: 0 })).toEqual({ freeShippingMinKrw: "thresholdRange" });
    expect(validateStoreDraft({ ...valid, freeShippingMinKrw: 10_000_001 })).toEqual({ freeShippingMinKrw: "thresholdRange" });
  });

  it("flags an intro over 2,000 characters and an address over 300", () => {
    expect(validateStoreDraft({ ...valid, introKo: "가".repeat(2001) })).toEqual({ introKo: "tooLong" });
    expect(validateStoreDraft({ ...valid, returnAddress: "가".repeat(301) })).toEqual({ returnAddress: "tooLong" });
  });

  it("flags a phone that is not a Korean mobile", () => {
    expect(validateStoreDraft({ ...valid, alimtalkPhone: "02-123-4567" })).toEqual({ alimtalkPhone: "phone" });
  });
});

describe("normalizePhone", () => {
  it("strips spaces and hyphens the way the server does", () => {
    expect(normalizePhone("010 2345-6789")).toBe("01023456789");
  });
});

describe("dispatch deadline", () => {
  it("offers 2 to 7 business days", () => {
    expect(DISPATCH_DAY_OPTIONS).toEqual([2, 3, 4, 5, 6, 7]);
  });

  it("flags values outside 2 to 7", () => {
    expect(validateStoreDraft({ ...valid, dispatchDeadlineDays: 1 })).toEqual({ dispatchDeadlineDays: "dispatchRange" });
    expect(validateStoreDraft({ ...valid, dispatchDeadlineDays: 8 })).toEqual({ dispatchDeadlineDays: "dispatchRange" });
    expect(validateStoreDraft({ ...valid, dispatchDeadlineDays: 7 })).toEqual({});
  });
});

describe("payout account", () => {
  it("requires a bank and 6 to 20 digits, ignoring hyphens and spaces", () => {
    expect(payoutAccountError("", "123-456-789")).toBe("bank");
    expect(payoutAccountError("004", "12345")).toBe("account");
    expect(payoutAccountError("004", "123456-78 9012")).toBeNull();
    expect(normalizeAccountNo("123-456 789")).toBe("123456789");
  });

  it("names known banks and keeps unknown codes", () => {
    expect(bankName("090")).toBe("카카오뱅크");
    expect(bankName("999")).toBe("999");
  });

  it("reports the 24 h hold until it ends", () => {
    const now = new Date("2026-12-14T00:00:00Z");
    expect(holdActive("2026-12-14T10:00:00Z", now)).toBe(true);
    expect(holdActive("2026-12-13T10:00:00Z", now)).toBe(false);
  });
});
