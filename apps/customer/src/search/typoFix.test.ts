import { describe, expect, it } from "vitest";
import { correctTypos, editDistance } from "./typoFix";

describe("editDistance", () => {
  it("counts single edits", () => {
    expect(editDistance("cardigen", "cardigan")).toBe(1);
    expect(editDistance("kitten", "sitting")).toBe(3);
  });
});

describe("correctTypos", () => {
  const vocabulary = ["cardigan", "linen", "wool"];
  it("fixes only the misspelled words", () => {
    expect(correctTypos("wool cardigen", vocabulary)).toBe("wool cardigan");
  });
  it("returns null when nothing needs fixing or nothing is close", () => {
    expect(correctTypos("cardigan", vocabulary)).toBeNull();
    expect(correctTypos("zzzzzz", vocabulary)).toBeNull();
    expect(correctTypos("bg", vocabulary)).toBeNull();
  });
});
