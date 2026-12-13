import { describe, expect, it } from "vitest";
import { hasMeasurements } from "./measurements";

describe("hasMeasurements", () => {
  it("is false for an empty chart", () => {
    expect(hasMeasurements([])).toBe(false);
  });

  it("is false when rows carry only size labels", () => {
    expect(hasMeasurements([{ size: "M" }, { size: "L" }])).toBe(false);
  });

  it("is true when any row has one measurement", () => {
    expect(hasMeasurements([{ size: "M" }, { size: "L", lengthCm: 70 }])).toBe(true);
  });
});
