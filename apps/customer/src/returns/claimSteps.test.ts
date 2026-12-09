import { describe, expect, it } from "vitest";
import { INITIAL_CLAIM_DRAFT, canContinue, claimSteps, photoIdsForRequest, photosRequired, shippingPayer } from "./claimSteps";

describe("shippingPayer", () => {
  it("charges the buyer for size fit and change of mind", () => {
    expect(shippingPayer("SIZE_MISMATCH")).toBe("BUYER");
    expect(shippingPayer("CHANGED_MIND")).toBe("BUYER");
  });
  it("charges the seller for defects, wrong items and misdescribed items", () => {
    expect(shippingPayer("DEFECTIVE")).toBe("SELLER");
    expect(shippingPayer("WRONG_ITEM")).toBe("SELLER");
    expect(shippingPayer("NOT_AS_DESCRIBED")).toBe("SELLER");
  });
});

describe("claimSteps", () => {
  it("includes the photo step only for defect and wrong item", () => {
    expect(claimSteps("DEFECTIVE")).toEqual(["product", "type", "reason", "photos", "outcome"]);
    expect(claimSteps("WRONG_ITEM")).toEqual(["product", "type", "reason", "photos", "outcome"]);
    expect(claimSteps("CHANGED_MIND")).toEqual(["product", "type", "reason", "outcome"]);
    expect(claimSteps(undefined)).toEqual(["product", "type", "reason", "outcome"]);
  });
});

describe("photosRequired", () => {
  it("is false until a reason is chosen", () => {
    expect(photosRequired(undefined)).toBe(false);
    expect(photosRequired("SIZE_MISMATCH")).toBe(false);
  });
});

describe("canContinue", () => {
  it("blocks the reason step until a reason is picked (no CHANGED_MIND default)", () => {
    expect(INITIAL_CLAIM_DRAFT.reason).toBeUndefined();
    expect(canContinue("reason", INITIAL_CLAIM_DRAFT)).toBe(false);
    expect(canContinue("reason", { ...INITIAL_CLAIM_DRAFT, reason: "DEFECTIVE" })).toBe(true);
  });
  it("keeps the photo step closed until at least one READY photo is attached (C-56)", () => {
    const defect = { ...INITIAL_CLAIM_DRAFT, reason: "DEFECTIVE" as const };
    expect(canContinue("photos", defect)).toBe(false);
    expect(canContinue("photos", { ...defect, photoIds: ["m1"] })).toBe(true);
  });
});

describe("photoIdsForRequest", () => {
  it("sends photos only for evidence-bearing reasons", () => {
    const draft = { ...INITIAL_CLAIM_DRAFT, photoIds: ["m1"] };
    expect(photoIdsForRequest({ ...draft, reason: "WRONG_ITEM" })).toEqual(["m1"]);
    expect(photoIdsForRequest({ ...draft, reason: "CHANGED_MIND" })).toEqual([]);
  });
});
