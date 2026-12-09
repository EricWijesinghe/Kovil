import { describe, expect, it } from "vitest";
import { mediaHeight, pageAt } from "./gallery";

describe("pageAt", () => {
  it("rounds the offset to the nearest page", () => {
    expect(pageAt(0, 300, 3)).toBe(0);
    expect(pageAt(160, 300, 3)).toBe(1);
    expect(pageAt(600, 300, 3)).toBe(2);
  });

  it("clamps overscroll to the first and last page", () => {
    expect(pageAt(-50, 300, 3)).toBe(0);
    expect(pageAt(5000, 300, 3)).toBe(2);
  });

  it("returns 0 for an empty gallery or unmeasured width", () => {
    expect(pageAt(100, 300, 0)).toBe(0);
    expect(pageAt(100, 0, 3)).toBe(0);
  });
});

describe("mediaHeight", () => {
  it("returns the 3:4 portrait height for a width", () => {
    expect(mediaHeight(390)).toBe(520);
    expect(mediaHeight(300)).toBe(400);
  });
});
