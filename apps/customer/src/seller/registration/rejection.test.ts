import { describe, expect, it } from "vitest";
import { firstFixIndex, parseRejection } from "./rejection";

const STEPS = ["basics", "categoryBrand", "photos", "options", "sizeMeasure", "cosmetic", "exposure"];

describe("parseRejection", () => {
  it("splits every reason and keeps the detail after the first colon", () => {
    expect(parseRejection("LABEL_MISSING:expiry_period,PROHIBITED_WORD:miracle cure")).toEqual([
      { code: "LABEL_MISSING", detail: "expiry_period" },
      { code: "PROHIBITED_WORD", detail: "miracle cure" },
    ]);
  });

  it("reads a bare code with no detail and drops blanks", () => {
    expect(parseRejection("MISSING_IMAGE, ,")).toEqual([{ code: "MISSING_IMAGE", detail: "" }]);
    expect(parseRejection("")).toEqual([]);
  });
});

describe("firstFixIndex", () => {
  it("jumps to the step that fixes the first reason", () => {
    expect(firstFixIndex(STEPS, parseRejection("MISSING_IMAGE,LABEL_MISSING:volume"))).toBe(2);
    expect(firstFixIndex(STEPS, parseRejection("MISSING_VARIANT"))).toBe(3);
    expect(firstFixIndex(STEPS, parseRejection("LABEL_MISSING:volume"))).toBe(5);
    expect(firstFixIndex(STEPS, parseRejection("PROHIBITED_WORD:miracle cure"))).toBe(0);
  });

  it("falls back to the first step for an unknown code", () => {
    expect(firstFixIndex(STEPS, parseRejection("SOMETHING_ELSE"))).toBe(0);
  });
});
