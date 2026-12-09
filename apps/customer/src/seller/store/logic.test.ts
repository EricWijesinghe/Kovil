import { describe, expect, it } from "vitest";
import type { SellerStore } from "../../api/sellerStore";
import { EMPTY_STORE, digitsToNumber, toDraft, toSaveBody, validateStoreDraft } from "./logic";

const saved: SellerStore = {
  introKo: "울 아우터", introEn: "Wool outerwear", shippingFeeKrw: 3000, freeShippingMinKrw: 50000,
  returnAddress: "서울 성동구", returnFeeKrw: 3000, alimtalkPhone: "01023456789", shipByBusinessDays: 3,
  updatedAt: "2026-12-09T00:00:00Z",
};

describe("store settings draft", () => {
  it("keeps only the editable fields of a saved store", () => {
    const draft = toDraft(saved);
    expect(draft).not.toHaveProperty("introEn");
    expect(draft.shipByBusinessDays).toBe(3);
  });

  it("falls back to the defaults when nothing came back", () => {
    expect(toDraft(undefined)).toEqual(EMPTY_STORE);
    expect(EMPTY_STORE.shipByBusinessDays).toBe(2);
  });

  it("accepts the defaults and a full valid store", () => {
    expect(validateStoreDraft(EMPTY_STORE)).toEqual([]);
    expect(validateStoreDraft(toDraft(saved))).toEqual([]);
  });

  it("rejects a ship-by deadline outside 1 to 7 business days", () => {
    expect(validateStoreDraft({ ...EMPTY_STORE, shipByBusinessDays: 0 })).toEqual(["shipByInvalid"]);
    expect(validateStoreDraft({ ...EMPTY_STORE, shipByBusinessDays: 8 })).toEqual(["shipByInvalid"]);
  });

  it("bounds the shipping fee and free-shipping threshold", () => {
    expect(validateStoreDraft({ ...EMPTY_STORE, shippingFeeKrw: 100_001 })).toEqual(["feeInvalid"]);
    expect(validateStoreDraft({ ...EMPTY_STORE, freeShippingMinKrw: 0 })).toEqual(["thresholdInvalid"]);
    expect(validateStoreDraft({ ...EMPTY_STORE, freeShippingMinKrw: null })).toEqual([]);
  });

  it("accepts a hyphenated Korean mobile and rejects a landline", () => {
    expect(validateStoreDraft({ ...EMPTY_STORE, alimtalkPhone: "010-2345-6789" })).toEqual([]);
    expect(validateStoreDraft({ ...EMPTY_STORE, alimtalkPhone: "02-123-4567" })).toEqual(["phoneInvalid"]);
  });

  it("sends trimmed text and a normalized phone", () => {
    const body = toSaveBody({ ...EMPTY_STORE, introKo: "  소개  ", alimtalkPhone: "010 2345-6789" });
    expect(body.introKo).toBe("소개");
    expect(body.alimtalkPhone).toBe("01023456789");
  });

  it("reads whole-number text input", () => {
    expect(digitsToNumber("3,000원")).toBe(3000);
    expect(digitsToNumber("")).toBe(0);
  });
});
