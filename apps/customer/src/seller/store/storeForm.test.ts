import { describe, expect, it } from "vitest";
import { draftFromForm, formFromSettings, storeFormErrors, STORE_LIMITS, type StoreForm } from "./storeForm";
import type { StoreSettings } from "./storeApi";

const settings: StoreSettings = {
  introKo: "울 아우터",
  introEn: "Wool outerwear",
  shippingFeeKrw: 3000,
  freeShippingMinKrw: 50000,
  returnAddress: "서울 성동구",
  returnFeeKrw: 3000,
  alimtalkPhone: "01023456789",
  shipByBusinessDays: 2,
  updatedAt: null,
};

const valid: StoreForm = formFromSettings(settings);

describe("store settings form", () => {
  it("loads server settings into editable fields", () => {
    expect(valid.shippingFee).toBe("3000");
    expect(valid.freeShippingOn).toBe(true);
    expect(valid.shipByDays).toBe(2);
  });

  it("maps a form back to the draft: digits only, no threshold when off, phone without hyphens", () => {
    const draft = draftFromForm({ ...valid, shippingFee: "3,000원", freeShippingOn: false, alimtalkPhone: "010-2345-6789" });
    expect(draft).toEqual({
      introKo: "울 아우터",
      shippingFeeKrw: 3000,
      freeShippingMinKrw: null,
      returnAddress: "서울 성동구",
      returnFeeKrw: 3000,
      alimtalkPhone: "01023456789",
      shipByBusinessDays: 2,
    });
  });

  it("accepts the current valid values", () => {
    expect(storeFormErrors(valid)).toEqual([]);
  });

  it("rejects an out-of-range ship-by deadline", () => {
    expect(storeFormErrors({ ...valid, shipByDays: 0 })).toEqual(["shipBy"]);
    expect(storeFormErrors({ ...valid, shipByDays: 6 })).toEqual(["shipBy"]);
  });

  it("rejects a free-shipping threshold of zero when it is on", () => {
    expect(storeFormErrors({ ...valid, freeShippingMin: "" })).toEqual(["thresholdRange"]);
    expect(storeFormErrors({ ...valid, freeShippingOn: false, freeShippingMin: "" })).toEqual([]);
  });

  it("rejects fees over the limit and non-mobile phone numbers", () => {
    expect(storeFormErrors({ ...valid, returnFee: String(STORE_LIMITS.feeMax + 1) })).toEqual(["feeRange"]);
    expect(storeFormErrors({ ...valid, alimtalkPhone: "02-123-4567" })).toEqual(["phone"]);
  });

  it("rejects an introduction over the character limit", () => {
    expect(storeFormErrors({ ...valid, introKo: "가".repeat(STORE_LIMITS.introChars + 1) })).toEqual(["introTooLong"]);
  });
});
