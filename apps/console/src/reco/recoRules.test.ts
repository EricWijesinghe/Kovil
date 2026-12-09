import { describe, expect, it } from "vitest";
import { DEFAULT_RECO, isIntIn, setWeight, validateRecoForm, weightSum, isSameReco } from "./recoRules";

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

  it("setWeight returns a new form and keeps the four weights summing to 1", () => {
    const next = setWeight(DEFAULT_RECO, "season", 0.3333);
    expect(next.season).toBe(0.33);
    expect(DEFAULT_RECO.season).toBe(0.2);
    expect(weightSum(next)).toBeCloseTo(1, 10);
    expect(validateRecoForm(next)).toEqual([]);
  });

  it("rescales the other weights in proportion when one changes", () => {
    const next = setWeight(DEFAULT_RECO, "preference", 0.6);
    expect(next.preference).toBe(0.6);
    // 40 hundredths spread over 20/20/20: 13 each, the leftover hundredth goes to the first key.
    expect(next.season).toBe(0.14);
    expect(next.recency).toBe(0.13);
    expect(next.popularity).toBe(0.13);
  });

  it("splits the remainder evenly when the other weights are all zero", () => {
    const zeroed = { ...DEFAULT_RECO, preference: 1, season: 0, recency: 0, popularity: 0 };
    const next = setWeight(zeroed, "preference", 0);
    expect(weightSum(next)).toBeCloseTo(1, 10);
    expect(next.season + next.recency + next.popularity).toBeCloseTo(1, 10);
  });

  it("clamps out-of-range slider values to 0..1", () => {
    expect(setWeight(DEFAULT_RECO, "season", 1.7).season).toBe(1);
    expect(setWeight(DEFAULT_RECO, "season", -0.5).season).toBe(0);
  });

  it("never drifts from 1 across many steps", () => {
    let form = DEFAULT_RECO;
    for (const [key, v] of [["preference", 0.37], ["popularity", 0.91], ["recency", 0.05], ["season", 0.5]] as const) {
      form = setWeight(form, key, v);
      expect(weightSum(form)).toBeCloseTo(1, 10);
    }
  });

  it("detects unchanged forms", () => {
    expect(isSameReco(DEFAULT_RECO, { ...DEFAULT_RECO })).toBe(true);
    expect(isSameReco(DEFAULT_RECO, { ...DEFAULT_RECO, exploreEvery: 4 })).toBe(false);
  });

  it("isIntIn accepts whole numbers inside the range only", () => {
    expect(isIntIn(2, { min: 2, max: 20 })).toBe(true);
    expect(isIntIn(Number.NaN, { min: 2, max: 20 })).toBe(false);
    expect(isIntIn(21, { min: 2, max: 20 })).toBe(false);
  });
});
