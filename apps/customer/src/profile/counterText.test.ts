import { describe, expect, it } from "vitest";
import { counterText } from "./counterText";

describe("counterText", () => {
  it("formats loaded counts with separators", () => {
    expect(counterText(2400)).toBe("2,400");
    expect(counterText(0)).toBe("0");
  });

  it("shows an em dash when the count did not load", () => {
    expect(counterText(null)).toBe("—");
  });
});
