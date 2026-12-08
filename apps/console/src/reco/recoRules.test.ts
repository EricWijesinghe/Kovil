import { describe, expect, it } from "vitest";
import type { RecoSettings } from "../api/reco";
import { validateReco, weightSum } from "./recoRules";

const BASE: RecoSettings = {
  wPreference: 0.4,
  wSeason: 0.2,
  wNewest: 0.2,
  wPopularity: 0.2,
  exploreRatio: 0.2,
  newProductDays: 7,
  sameSellerConsecutive: 2,
  popularityCapPct: 0.95,
};

describe("weightSum", () => {
  it("ignores float noise in the total", () => {
    expect(weightSum({ ...BASE, wPreference: 0.1, wSeason: 0.2, wNewest: 0.3, wPopularity: 0.4 })).toBe(1);
  });
});

describe("validateReco", () => {
  it("accepts the default settings", () => {
    expect(validateReco(BASE)).toBeNull();
  });
  it("flags weights that do not total 1.000", () => {
    expect(validateReco({ ...BASE, wPreference: 0.5 })).toBe("weights");
  });
  it("flags out-of-range counts and ratios", () => {
    expect(validateReco({ ...BASE, newProductDays: 31 })).toBe("range");
    expect(validateReco({ ...BASE, exploreRatio: 1.5 })).toBe("range");
    expect(validateReco({ ...BASE, popularityCapPct: 0.4 })).toBe("range");
  });
});
