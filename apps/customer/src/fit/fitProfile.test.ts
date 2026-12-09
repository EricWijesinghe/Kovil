import { describe, expect, it } from "vitest";
import { describeRecommendation, primaryUsualSize, toFitRequest, validateFitForm, type FitFormInput } from "./fitProfile";

const base: FitFormInput = { bodyOptIn: true, height: "170", weight: "60", bodyShape: "SLIM", usualSizes: [] };

describe("validateFitForm", () => {
  it("accepts in-range metrics and blank optional fields", () => {
    expect(validateFitForm(base)).toEqual({});
    expect(validateFitForm({ ...base, height: "", weight: "" })).toEqual({});
  });

  it("rejects out-of-range or non-integer metrics only when opted in", () => {
    expect(validateFitForm({ ...base, height: "99" })).toEqual({ height: true });
    expect(validateFitForm({ ...base, weight: "60.5" })).toEqual({ weight: true });
    expect(validateFitForm({ ...base, bodyOptIn: false, height: "5" })).toEqual({});
  });

  it("flags half-filled usual size rows", () => {
    expect(validateFitForm({ ...base, usualSizes: [{ category: "top", size: "" }] })).toEqual({ usualSizes: true });
    expect(validateFitForm({ ...base, usualSizes: [{ category: "", size: "" }] })).toEqual({});
  });
});

describe("toFitRequest", () => {
  it("drops metrics when not opted in and trims usual sizes", () => {
    const req = toFitRequest({ ...base, bodyOptIn: false, usualSizes: [{ category: " top ", size: " M " }, { category: "", size: "" }] });

    expect(req).toEqual({ bodyOptIn: false, heightCm: null, weightKg: null, bodyShape: "SLIM", usualSizes: { top: "M" } });
  });

  it("sends integer metrics when opted in", () => {
    expect(toFitRequest(base)).toMatchObject({ heightCm: 170, weightKg: 60 });
  });
});

describe("describeRecommendation", () => {
  it("returns none when there is no size", () => {
    expect(describeRecommendation({ size: null, confidencePercent: null, sampleSize: 0, basis: "NO_DATA" }).key).toBe("fit.recommend.none");
  });

  it("omits confidence below the sample floor", () => {
    expect(describeRecommendation({ size: "M", confidencePercent: null, sampleSize: 2, basis: "USUAL_SIZE" })).toEqual({
      key: "fit.recommend.sizeOnly",
      args: { size: "M" },
    });
  });

  it("carries size, percent and sample into the full line", () => {
    expect(describeRecommendation({ size: "M", confidencePercent: 82, sampleSize: 40, basis: "USUAL_SIZE" })).toEqual({
      key: "fit.recommend.withConfidence",
      args: { size: "M", pct: 82, count: 40 },
    });
  });
});

describe("primaryUsualSize", () => {
  it("returns the first saved usual size, skipping blanks", () => {
    expect(primaryUsualSize({ top: "", bottom: " M " })).toBe("M");
    expect(primaryUsualSize({})).toBeUndefined();
  });
});
