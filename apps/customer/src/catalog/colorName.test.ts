import { describe, expect, it } from "vitest";
import { colorDotOf, colorLabelOf } from "./colorName";

const translate = (key: string) => `T(${key})`;

describe("colorDotOf", () => {
  it("maps standard codes to a dot and ignores free names", () => {
    expect(colorDotOf("navy")).toBe("#1F2A44");
    expect(colorDotOf(null)).toBeUndefined();
    expect(colorDotOf("sunset")).toBeUndefined();
  });
});

describe("colorLabelOf", () => {
  it("translates a standard colour through its code", () => {
    expect(colorLabelOf({ color: "네이비", colorCode: "navy" }, translate)).toBe("T(pdp.color.navy)");
  });

  it("keeps the seller's free name when there is no standard code", () => {
    expect(colorLabelOf({ color: "sunset orange", colorCode: null }, translate)).toBe("sunset orange");
  });
});
