import { describe, expect, it } from "vitest";
import { DEFAULT_RECO, setWeight, validateRecoForm, weightSum, isSameReco } from "./recoRules";

describe("recoRules", () => {
  it("accepts the seeded defaults", () => {
    expect(validateRecoForm(DEFAULT_RECO)).toEqual([]);
    expect(weightSum(DEFAULT_RECO)).toBeCloseTo(1);
  });

  it("flags weights that do not sum to 1", () => {
    expect(validateRecoForm({ ...DEFAULT_RECO, preference: 0.6 })).toEqual(["sum"]);
  });

  it("flags a weight outside 0..1", () => {
    expect(validateRecoForm({ ...DEFAULT_RECO, preference: 1.2, season: -0.2 })).toContain("weight");
  });

  it("bounds the exploration ratio and exposure window", () => {
    expect(validateRecoForm({ ...DEFAULT_RECO, exploreEvery: 1 })).toEqual(["exploreEvery"]);
    expect(validateRecoForm({ ...DEFAULT_RECO, exploreEvery: 2.5 })).toEqual(["exploreEvery"]);
    expect(validateRecoForm({ ...DEFAULT_RECO, newExposureDays: 31 })).toEqual(["newExposureDays"]);
    expect(validateRecoForm({ ...DEFAULT_RECO, exploreEvery: 20, newExposureDays: 30 })).toEqual([]);
  });

  it("setWeight returns a new form and rounds to two decimals", () => {
    const next = setWeight(DEFAULT_RECO, "season", 0.3333);
    expect(next.season).toBe(0.33);
    expect(DEFAULT_RECO.season).toBe(0.2);
  });

  it("detects unchanged forms", () => {
    expect(isSameReco(DEFAULT_RECO, { ...DEFAULT_RECO })).toBe(true);
    expect(isSameReco(DEFAULT_RECO, { ...DEFAULT_RECO, exploreEvery: 4 })).toBe(false);
  });
});
