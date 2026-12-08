import { describe, expect, it } from "vitest";
import { formatCmInch } from "./size";

describe("formatCmInch", () => {
  it("shows cm with the inch conversion to one decimal", () => {
    expect(formatCmInch(52)).toBe("52 cm / 20.5 in");
  });

  it("rejects negative measurements", () => {
    expect(() => formatCmInch(-2)).toThrow(RangeError);
  });
});
