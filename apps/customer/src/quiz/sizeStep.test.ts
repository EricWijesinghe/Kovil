import { describe, expect, it } from "vitest";
import { WAIST_REFERENCE, cmToFeetInches, parseHeightCm, waistLabel } from "./sizeStep";

describe("waist reference (prototype c-quiz-3 Pants (waist))", () => {
  it("lists 24-30 with the Korean size in brackets", () => {
    expect(WAIST_REFERENCE.map((w) => w.waist)).toEqual(["24", "26", "28", "30"]);
    expect(waistLabel(WAIST_REFERENCE[1]!)).toBe("26 (KR M)");
  });
});

describe("height", () => {
  it("parses whole centimetres within 100-250", () => {
    expect(parseHeightCm("165")).toBe(165);
    expect(parseHeightCm(" 170 ")).toBe(170);
    expect(parseHeightCm("")).toBeNull();
    expect(parseHeightCm("99")).toBeNull();
    expect(parseHeightCm("251")).toBeNull();
    expect(parseHeightCm("16a")).toBeNull();
  });

  it("shows feet and inches next to centimetres", () => {
    expect(cmToFeetInches(165)).toBe("5'5\"");
    expect(cmToFeetInches(180)).toBe("5'11\"");
    expect(cmToFeetInches(183)).toBe("6'0\"");
  });
});
