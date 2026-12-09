import { describe, expect, it } from "vitest";
import { CLAIM_TYPES, INITIAL_CLAIM_DRAFT, canContinue, claimSteps, photosRequired, shippingPayer, won } from "./claimSteps";

describe("shippingPayer", () => {
  it("charges the buyer for size fit and change of mind", () => {
    expect(shippingPayer("SIZE_MISMATCH")).toBe("BUYER");
    expect(shippingPayer("CHANGED_MIND")).toBe("BUYER");
  });
  it("charges the seller for defects, wrong items, misdescribed and late items", () => {
    expect(shippingPayer("DEFECTIVE")).toBe("SELLER");
    expect(shippingPayer("WRONG_ITEM")).toBe("SELLER");
    expect(shippingPayer("NOT_AS_DESCRIBED")).toBe("SELLER");
    expect(shippingPayer("ARRIVED_LATE")).toBe("SELLER");
  });
});

describe("claimSteps", () => {
  it("includes the photo step only for defect and wrong item, before resolution", () => {
    expect(claimSteps("DEFECTIVE")).toEqual(["product", "type", "reason", "photos", "resolution", "outcome"]);
    expect(claimSteps("WRONG_ITEM")).toEqual(["product", "type", "reason", "photos", "resolution", "outcome"]);
    expect(claimSteps("CHANGED_MIND")).toEqual(["product", "type", "reason", "resolution", "outcome"]);
    expect(claimSteps("ARRIVED_LATE")).toEqual(["product", "type", "reason", "resolution", "outcome"]);
    expect(claimSteps(undefined)).toEqual(["product", "type", "reason", "resolution", "outcome"]);
  });
  it("offers a help option on the type step that files no claim", () => {
    expect(CLAIM_TYPES).toEqual(["RETURN", "EXCHANGE", "HELP"]);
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
    expect(canContinue("reason", INITIAL_CLAIM_DRAFT, false)).toBe(false);
    expect(canContinue("reason", { ...INITIAL_CLAIM_DRAFT, reason: "DEFECTIVE" }, false)).toBe(true);
  });
  it("requires at least one uploaded photo on the photo step", () => {
    expect(canContinue("photos", { ...INITIAL_CLAIM_DRAFT, reason: "DEFECTIVE" }, false)).toBe(false);
    expect(canContinue("photos", { ...INITIAL_CLAIM_DRAFT, reason: "DEFECTIVE", photoMediaIds: ["m1"] }, false)).toBe(true);
  });
  it("follows the host's resolution readiness on the resolution step", () => {
    expect(canContinue("resolution", INITIAL_CLAIM_DRAFT, false)).toBe(false);
    expect(canContinue("resolution", INITIAL_CLAIM_DRAFT, true)).toBe(true);
  });
});

describe("won", () => {
  it("formats the round-trip return shipping as the proto shows it", () => {
    expect(won(6000)).toBe("₩6,000");
  });
});
