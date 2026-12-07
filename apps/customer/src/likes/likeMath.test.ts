import { describe, expect, it } from "vitest";
import { toggledCount } from "./likeMath";

describe("toggledCount", () => {
  it("adds one on like and removes one on unlike", () => {
    expect(toggledCount(4, true)).toBe(5);
    expect(toggledCount(4, false)).toBe(3);
  });

  it("never goes below zero", () => {
    expect(toggledCount(0, false)).toBe(0);
  });
});
