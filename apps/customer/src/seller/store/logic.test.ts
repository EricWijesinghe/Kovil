import { describe, expect, it, vi } from "vitest";
import type { StoreSettings } from "../../api/sellerStore";
import { DISPATCH_DAY_OPTIONS, introForDisplay, runSaveStore, toDraft, toForm, validateStoreForm, type StoreForm } from "./logic";

const saved: StoreSettings = {
  introKo: "매일 입기 좋은 울", introEn: "Wool for every day", shippingFeeKrw: 3000, freeShippingMinKrw: 50000,
  returnAddress: "서울 성동구 1", returnFeeKrw: 3000, alimtalkPhone: "01023456789", dispatchDeadlineDays: 2, updatedAt: null,
};

const valid: StoreForm = {
  introKo: " 소개 ", shippingFee: "3000", freeShippingMin: "", returnAddress: " 서울 ", returnFee: "0",
  dispatchDays: 2, alimtalkPhone: "010-2345-6789",
};

describe("store form", () => {
  it("offers the prototype's dispatch deadline choices, 1 to 7 business days", () => {
    expect(DISPATCH_DAY_OPTIONS).toEqual([1, 2, 3, 4, 5, 6, 7]);
  });

  it("maps saved settings into the form and back to a clean draft", () => {
    const form = toForm(saved);
    expect(form.freeShippingMin).toBe("50000");
    expect(toDraft({ ...form, freeShippingMin: "", alimtalkPhone: "010 2345-6789" })).toEqual({
      introKo: "매일 입기 좋은 울", shippingFeeKrw: 3000, freeShippingMinKrw: null,
      returnAddress: "서울 성동구 1", returnFeeKrw: 3000, alimtalkPhone: "01023456789", dispatchDeadlineDays: 2,
    });
  });

  it("accepts a valid form and refuses each out-of-range field with its own key", () => {
    expect(validateStoreForm(valid)).toEqual([]);
    expect(validateStoreForm({ ...valid, shippingFee: "100001" })).toEqual(["sellerStore.errors.feeInvalid"]);
    expect(validateStoreForm({ ...valid, freeShippingMin: "10000001" })).toEqual(["sellerStore.errors.thresholdInvalid"]);
    expect(validateStoreForm({ ...valid, dispatchDays: 8 })).toEqual(["sellerStore.errors.dispatchInvalid"]);
    expect(validateStoreForm({ ...valid, alimtalkPhone: "02-123-4567" })).toEqual(["sellerStore.errors.phoneInvalid"]);
    expect(validateStoreForm({ ...valid, introKo: "가".repeat(2001) })).toEqual(["sellerStore.errors.introTooLong"]);
  });

  it("shows the English introduction when present and the Korean one otherwise", () => {
    expect(introForDisplay(saved)).toBe("Wool for every day");
    expect(introForDisplay({ introKo: "소개", introEn: "" })).toBe("소개");
  });
});

describe("runSaveStore", () => {
  it("saves the normalised draft once the form is valid", async () => {
    const update = vi.fn().mockResolvedValue(saved);
    const result = await runSaveStore({ update }, valid);
    expect(result).toEqual({ ok: true, value: saved });
    expect(update).toHaveBeenCalledWith(expect.objectContaining({ introKo: "소개", alimtalkPhone: "01023456789" }));
  });

  it("does not call the server when validation fails", async () => {
    const update = vi.fn();
    expect(await runSaveStore({ update }, { ...valid, dispatchDays: 9 })).toEqual({ ok: false, errorKey: "sellerStore.errors.dispatchInvalid" });
    expect(update).not.toHaveBeenCalled();
  });

  it("maps a failed save to a generic error key", async () => {
    const update = vi.fn().mockRejectedValue(new Error("500"));
    expect(await runSaveStore({ update }, valid)).toEqual({ ok: false, errorKey: "sellerStore.errors.saveFailed" });
  });
});
