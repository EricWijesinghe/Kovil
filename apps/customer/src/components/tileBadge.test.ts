import { describe, expect, it } from "vitest";
import { tileBadge } from "./tileBadge";

describe("tileBadge", () => {
  it("marks exploration cards as discover, even with a saving", () => {
    expect(tileBadge("EXPLORATION", 20)).toBe("discover");
  });
  it("shows the save badge only for non-exploration cards with a saving", () => {
    expect(tileBadge("RANKED", 20)).toBe("save");
    expect(tileBadge(undefined, 5)).toBe("save");
  });
  it("shows no badge without a saving", () => {
    expect(tileBadge("RANKED", 0)).toBe("none");
    expect(tileBadge(undefined, 0)).toBe("none");
  });
});
