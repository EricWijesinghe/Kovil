import { describe, expect, it } from "vitest";
import { surveyBandKind } from "./bandRules";

describe("surveyBandKind", () => {
  it("shows the sign-up band to guests", () => {
    expect(surveyBandKind(null, undefined)).toBe("guest");
  });
  it("shows the survey band to members who have not completed the survey", () => {
    expect(surveyBandKind("tok", false)).toBe("survey");
  });
  it("hides the band for members who completed the survey", () => {
    expect(surveyBandKind("tok", true)).toBeNull();
  });
  it("hides the band while the survey status is still loading", () => {
    expect(surveyBandKind("tok", undefined)).toBeNull();
  });
});
