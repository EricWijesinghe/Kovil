import { describe, expect, it } from "vitest";
import { COLOR_STANDARD, matchColorCode, mergeSizeRows, missingMeasurements, sizeMeasureErrors, toInches, TOP_SIZE_REFERENCE } from "./sizeMeasure";

describe("size conversion table", () => {
  it("maps a Korean top size to US, EU, UK and JP references", () => {
    expect(TOP_SIZE_REFERENCE["66"]).toEqual({ us: "8", eu: "36", uk: "10", jp: "9" });
  });

  it("converts cm to inches rounded to one decimal", () => {
    expect(toInches(2.54)).toBe(1);
    expect(toInches(56)).toBe(22);
    expect(toInches(58)).toBe(22.8);
  });
});

describe("measurement validation", () => {
  it("requires at least one size row", () => {
    expect(sizeMeasureErrors([])).toEqual(["sizeRequired"]);
  });

  it("flags blank chest and length cells per row", () => {
    const rows = [{ size: "55", chestCm: 56, lengthCm: 58 }, { size: "66", chestCm: 58 }];
    expect(missingMeasurements(rows)).toEqual([{ row: 1, field: "lengthCm" }]);
    expect(sizeMeasureErrors(rows)).toEqual(["measurementRequired"]);
  });

  it("passes when every row has chest and length", () => {
    expect(sizeMeasureErrors([{ size: "55", chestCm: 56, lengthCm: 58 }])).toEqual([]);
  });

  it("keeps entered measurements when sizes are retyped", () => {
    const existing = [{ size: "55", chestCm: 56, lengthCm: 58 }];
    expect(mergeSizeRows("55, 66", existing)).toEqual([{ size: "55", chestCm: 56, lengthCm: 58 }, { size: "66" }]);
  });
});

describe("colour mapping", () => {
  it("maps a free colour name to a standard code by English or Korean name", () => {
    expect(matchColorCode("  Navy ")).toBe("navy");
    expect(matchColorCode("네이비")).toBe("navy");
    expect(matchColorCode("ivory")).toBe("ivory");
  });

  it("returns undefined for blank or unknown names", () => {
    expect(matchColorCode("")).toBeUndefined();
    expect(matchColorCode("sunset orange")).toBeUndefined();
  });

  it("keeps the standard list in sync with the backend enum size", () => {
    expect(COLOR_STANDARD).toHaveLength(12);
  });
});
