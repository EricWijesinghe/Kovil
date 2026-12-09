import { describe, expect, it } from "vitest";
import { NO_TERMS, allAgreed, requiredAgreed, toggleAll, toggleItem } from "./termsAgreement";

describe("termsAgreement", () => {
  it("agree-to-all sets every item and clears them again", () => {
    const on = toggleAll(NO_TERMS);
    expect(allAgreed(on)).toBe(true);
    expect(toggleAll(on)).toEqual(NO_TERMS);
  });

  it("all three required items gate continue", () => {
    const twoOfThree = toggleItem(toggleItem(NO_TERMS, "terms"), "privacy");
    expect(requiredAgreed(twoOfThree)).toBe(false);
    expect(requiredAgreed(toggleItem(twoOfThree, "age14"))).toBe(true);
  });

  it("optional marketing does not gate continue", () => {
    expect(requiredAgreed(toggleItem(NO_TERMS, "marketing"))).toBe(false);
  });

  it("toggleItem does not mutate its input", () => {
    toggleItem(NO_TERMS, "terms");
    expect(NO_TERMS.terms).toBe(false);
  });
});
